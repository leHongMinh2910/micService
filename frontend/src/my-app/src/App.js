import './App.css';
import { useEffect, useMemo, useState } from 'react';

const initialLogin = { username: '', password: '' };
const initialBooking = {};
const QR_TIMEOUT_SECONDS = 60;

function App() {
  const [loginForm, setLoginForm] = useState(initialLogin);
  const [token, setToken] = useState(() => localStorage.getItem('ticket_token') || '');
  const [user, setUser] = useState(() => decodeToken(localStorage.getItem('ticket_token') || ''));
  const [tickets, setTickets] = useState([]);
  const [bookingForms, setBookingForms] = useState(initialBooking);
  const [orders, setOrders] = useState([]);
  const [selectedOrder, setSelectedOrder] = useState(null);
  const [statusMessage, setStatusMessage] = useState('Dang cho dang nhap.');
  const [isLoadingTickets, setIsLoadingTickets] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [countdownSeconds, setCountdownSeconds] = useState(null);
  const [liveNotice, setLiveNotice] = useState('');

  const authenticatedFetch = useMemo(() => {
    return (url, options = {}) => {
      const headers = new Headers(options.headers || {});
      if (token) {
        headers.set('Authorization', `Bearer ${token}`);
      }
      if (!headers.has('Content-Type') && options.body) {
        headers.set('Content-Type', 'application/json');
      }
      return fetch(url, { ...options, headers });
    };
  }, [token]);

  useEffect(() => {
    if (!token || !user?.userId) {
      return undefined;
    }

    fetchTickets(authenticatedFetch, setTickets, setStatusMessage, setIsLoadingTickets);
    fetchOrders(authenticatedFetch, user.userId, setOrders);

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const notificationHost = window.location.port === '3000'
      ? 'localhost:5004'
      : `${window.location.hostname}:5004`;
    const socket = new WebSocket(`${protocol}//${notificationHost}/ws-notifications-native?userId=${user.userId}`);

    socket.onopen = () => {
      setStatusMessage('Da ket noi kenh realtime.');
    };

    socket.onmessage = (event) => {
      const payload = JSON.parse(event.data);
      console.log('notification websocket message', payload);

      if (!payload.orderId) {
        setStatusMessage(payload.message || 'Khong tao duoc don hang.');
        if (payload.eventType === 'TICKET_SOLD_OUT') {
          setLiveNotice(payload.message || `Ve #${payload.ticketId} da het.`);
          refreshTickets(authenticatedFetch, setTickets, setIsLoadingTickets);
        }
        return;
      }

      const normalizedOrder = normalizeOrder(payload);
      setOrders((current) => upsertOrder(current, normalizedOrder));
      setSelectedOrder(normalizedOrder);

      if (normalizedOrder.status === 'COMPLETED') {
        setStatusMessage(`Thanh toan thanh cong cho order #${normalizedOrder.orderId}.`);
        setLiveNotice(`Order #${normalizedOrder.orderId} da thanh toan thanh cong.`);
        refreshTickets(authenticatedFetch, setTickets, setIsLoadingTickets);
        return;
      }

      if (normalizedOrder.status === 'FAILED') {
        setStatusMessage(`Order #${normalizedOrder.orderId} da timeout sau 5 phut.`);
        setLiveNotice(`Order #${normalizedOrder.orderId} da het han thanh toan.`);
        refreshTickets(authenticatedFetch, setTickets, setIsLoadingTickets);
        return;
      }

      setStatusMessage(payload.message || 'Don hang da tao. Quet QR trong 1 phut.');
    };

    socket.onerror = () => {
      setStatusMessage('Khong ket noi duoc WebSocket notificationService.');
    };

    return () => {
      socket.close();
    };
  }, [token, user, authenticatedFetch]);

  useEffect(() => {
    if (!token || !user?.userId) {
      return undefined;
    }

    const intervalId = window.setInterval(async () => {
      const latestOrders = await fetchOrders(authenticatedFetch, user.userId, setOrders);
      if (!latestOrders.length) {
        return;
      }

      const latestSelectedOrder = selectedOrder
        ? latestOrders.find((order) => order.id === selectedOrder.id)
        : null;

      if (latestSelectedOrder && latestSelectedOrder.status !== selectedOrder.status) {
        setSelectedOrder(latestSelectedOrder);

        if (latestSelectedOrder.status === 'COMPLETED') {
          setStatusMessage(`Thanh toan thanh cong cho order #${latestSelectedOrder.orderId}.`);
          setLiveNotice(`Order #${latestSelectedOrder.orderId} da thanh toan thanh cong.`);
          refreshTickets(authenticatedFetch, setTickets, setIsLoadingTickets);
        } else if (latestSelectedOrder.status === 'FAILED') {
          setStatusMessage(`Order #${latestSelectedOrder.orderId} da timeout sau 5 phut.`);
          setLiveNotice(`Order #${latestSelectedOrder.orderId} da het han thanh toan.`);
          refreshTickets(authenticatedFetch, setTickets, setIsLoadingTickets);
        }
      }
    }, 3000);

    return () => {
      window.clearInterval(intervalId);
    };
  }, [token, user, authenticatedFetch, selectedOrder]);

  useEffect(() => {
    if (!selectedOrder?.qrExpiresAt || selectedOrder.status !== 'PENDING') {
      setCountdownSeconds(null);
      return undefined;
    }

    const tick = () => {
      const expiresAt = new Date(selectedOrder.qrExpiresAt).getTime();
      const remaining = Math.max(0, Math.ceil((expiresAt - Date.now()) / 1000));
      setCountdownSeconds(remaining);
    };

    tick();
    const intervalId = window.setInterval(tick, 1000);

    return () => {
      window.clearInterval(intervalId);
    };
  }, [selectedOrder?.orderId, selectedOrder?.qrExpiresAt, selectedOrder?.status]);

  const handleLoginChange = (event) => {
    const { name, value } = event.target;
    setLoginForm((current) => ({ ...current, [name]: value }));
  };

  const handleLogin = async (event) => {
    event.preventDefault();
    setStatusMessage('Dang dang nhap...');

    try {
      const response = await fetch('/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(loginForm),
      });

      if (!response.ok) {
        throw new Error('Dang nhap that bai');
      }

      const data = await response.json();
      const decoded = decodeToken(data.token);
      localStorage.setItem('ticket_token', data.token);
      setToken(data.token);
      setUser(decoded);
      setStatusMessage(`Xin chao ${decoded?.username || loginForm.username}.`);
    } catch (error) {
      setStatusMessage(error.message);
    }
  };

  const handleLogout = () => {
    localStorage.removeItem('ticket_token');
    setToken('');
    setUser(null);
    setTickets([]);
    setOrders([]);
    setSelectedOrder(null);
    setBookingForms(initialBooking);
    setLoginForm(initialLogin);
    setStatusMessage('Da dang xuat.');
  };

  const handleQuantityChange = (ticketId, value) => {
    setBookingForms((current) => ({
      ...current,
      [ticketId]: value,
    }));
  };

  const handleBookTicket = async (ticket) => {
    const quantity = Number(bookingForms[ticket.id] || 1);
    if (!quantity || quantity < 1) {
      setStatusMessage('So luong ve phai lon hon 0.');
      return;
    }

    setIsSubmitting(true);
    setStatusMessage(`Dang gui yeu cau dat ${quantity} ve ${ticket.standsDetail}...`);

    try {
      const response = await authenticatedFetch('/order', {
        method: 'POST',
        body: JSON.stringify({
          ticketId: ticket.id,
          matchId: ticket.matchId,
          quantity,
        }),
      });

      if (!response.ok) {
        throw new Error('Gui yeu cau dat ve that bai');
      }

      setStatusMessage('Yeu cau da gui. Dang doi notification tu orderService...');
      window.setTimeout(async () => {
        const latestOrders = await fetchOrders(authenticatedFetch, user.userId, setOrders);
        const latestPendingOrder = latestOrders.find((order) => order.status === 'PENDING');
        if (latestPendingOrder) {
          setSelectedOrder(latestPendingOrder);
          setStatusMessage(`Da tao QR cho order #${latestPendingOrder.orderId}.`);
        }
      }, 1200);
    } catch (error) {
      setStatusMessage(error.message);
    } finally {
      setIsSubmitting(false);
    }
  };

  const qrExpired = selectedOrder?.status === 'PENDING' && countdownSeconds !== null && countdownSeconds <= 0;

  return (
    <div className="page-shell">
      <main className="layout">
        <section className="hero-panel">
          <div className="hero-copy-block">
            <p className="eyebrow">Realtime Ticket Checkout</p>
            <h1>Dat ve, nhan QR, nghe socket bao ket qua.</h1>
            <p className="hero-copy">
              QR chi hien 1 phut tren giao dien. Notification realtime da duoc tach sang notificationService, con backend van giu order pending toi da 5 phut truoc khi phat `order-fail` de ticket-service cong lai kho.
            </p>
          </div>
          <div className="status-card compact-status">
            <span className="status-label">Trang thai he thong</span>
            <strong>{statusMessage}</strong>
          </div>
          <div className="legend-grid slim-grid">
            <div>
              <span className="legend-value">1m</span>
              <span className="legend-label">QR timeout</span>
            </div>
            <div>
              <span className="legend-value">5m</span>
              <span className="legend-label">Auto fail</span>
            </div>
            <div>
              <span className="legend-value">WS</span>
              <span className="legend-label">Live update</span>
            </div>
          </div>
        </section>

        <section className="content-panel">
          {liveNotice ? <div className="panel-block live-notice">{liveNotice}</div> : null}
          {!token ? (
            <form className="auth-card" onSubmit={handleLogin}>
              <div>
                <p className="card-kicker">Dang nhap</p>
                <h2>Mo phong user mua ve</h2>
              </div>
              <label>
                Username
                <input name="username" value={loginForm.username} onChange={handleLoginChange} placeholder="Nhap username" />
              </label>
              <label>
                Password
                <input name="password" type="password" value={loginForm.password} onChange={handleLoginChange} placeholder="Nhap password" />
              </label>
              <button type="submit">Dang nhap</button>
            </form>
          ) : (
            <>
              <div className="toolbar compact-toolbar">
                <div>
                  <p className="card-kicker">Nguoi dung</p>
                  <h2>{user?.username || 'User'}</h2>
                  <span>User ID: {user?.userId}</span>
                </div>
                <div className="toolbar-actions">
                  <button className="ghost-button" onClick={() => fetchOrders(authenticatedFetch, user.userId, setOrders)}>Tai lai order</button>
                  <button className="ghost-button" onClick={handleLogout}>Dang xuat</button>
                </div>
              </div>

              <section className="panel-block">
                <div className="section-head compact-head">
                  <div>
                    <p className="card-kicker">Danh sach ve</p>
                    <h3>Chon hang ghe va so luong</h3>
                  </div>
                  <button className="ghost-button" onClick={() => fetchTickets(authenticatedFetch, setTickets, setStatusMessage, setIsLoadingTickets)}>
                    {isLoadingTickets ? 'Dang tai...' : 'Tai lai ve'}
                  </button>
                </div>
                <div className="ticket-grid compact-ticket-grid">
                  {tickets.map((ticket) => (
                    <article key={ticket.id} className="ticket-card compact-ticket-card">
                      <div className="ticket-topline">
                        <span>{ticket.matchName}</span>
                        <span>#{ticket.matchId}</span>
                      </div>
                      <h4>{ticket.standsDetail}</h4>
                      <p className="price">{formatCurrency(ticket.price)}</p>
                      <p className="stock">Con lai {ticket.quantity} ve</p>
                      <div className="ticket-actions compact-actions">
                        <input
                          type="number"
                          min="1"
                          value={bookingForms[ticket.id] || 1}
                          onChange={(event) => handleQuantityChange(ticket.id, event.target.value)}
                        />
                        <button disabled={isSubmitting || ticket.quantity <= 0} onClick={() => handleBookTicket(ticket)}>
                          Dat ngay
                        </button>
                      </div>
                    </article>
                  ))}
                </div>
              </section>

              <section className="panel-columns tighter-columns">
                <div className="panel-block qr-panel">
                  <div className="section-head compact-head">
                    <div>
                      <p className="card-kicker">Thanh toan</p>
                      <h3>Theo doi QR hien tai</h3>
                    </div>
                    {selectedOrder?.orderId ? <span className="status-pill status-pill--neutral">Order #{selectedOrder.orderId}</span> : null}
                  </div>

                  {!selectedOrder ? (
                    <p className="empty-state">Chua co order nao duoc chon.</p>
                  ) : selectedOrder.status === 'COMPLETED' ? (
                    <div className="result-card result-card--success">
                      <span className="result-tag">Thanh cong</span>
                      <h4>Thanh toan da xong</h4>
                      <p>Socket da nhan su kien `order-paid-topic`, QR duoc tat ngay lap tuc.</p>
                      <div className="qr-meta compact-meta">
                        <div>
                          <span>So tien</span>
                          <strong>{formatCurrency(selectedOrder.totalAmount)}</strong>
                        </div>
                        <div>
                          <span>Noi dung CK</span>
                          <strong>{selectedOrder.transferContent}</strong>
                        </div>
                      </div>
                    </div>
                  ) : selectedOrder.status === 'FAILED' ? (
                    <div className="result-card result-card--failed">
                      <span className="result-tag">Failed</span>
                      <h4>Order da bi huy</h4>
                      <p>Backend da quet qua moc 5 phut va phat `order-fail` de tra lai so luong ve.</p>
                    </div>
                  ) : qrExpired ? (
                    <div className="result-card result-card--expired">
                      <span className="result-tag">QR timeout</span>
                      <h4>Ma QR da an sau 1 phut</h4>
                      <p>Order van co the cho backend xu ly den khi het 5 phut. Neu khong thanh cong, ticket se duoc tra lai kho.</p>
                    </div>
                  ) : (
                    <>
                      <div className="countdown-banner">
                        <span>QR con hieu luc</span>
                        <strong>{formatCountdown(countdownSeconds ?? QR_TIMEOUT_SECONDS)}</strong>
                      </div>
                      <img className="qr-image" src={selectedOrder.qrImageUrl} alt="SePay QR" />
                      <div className="qr-meta compact-meta">
                        <div>
                          <span>So tien</span>
                          <strong>{formatCurrency(selectedOrder.totalAmount)}</strong>
                        </div>
                        <div>
                          <span>Noi dung CK</span>
                          <strong>{selectedOrder.transferContent}</strong>
                        </div>
                        <div>
                          <span>Trang thai</span>
                          <strong>{selectedOrder.status}</strong>
                        </div>
                      </div>
                    </>
                  )}
                </div>

                <div className="panel-block history-panel">
                  <div className="section-head compact-head">
                    <div>
                      <p className="card-kicker">Lich su order</p>
                      <h3>Cap nhat theo websocket</h3>
                    </div>
                    <span className="status-pill">{orders.length} order</span>
                  </div>
                  <div className="history-list">
                    {orders.length === 0 ? (
                      <p className="empty-state">Chua co order nao.</p>
                    ) : (
                      orders.map((order) => (
                        <button
                          key={order.id}
                          type="button"
                          className={`history-item history-item--button history-item--${order.status.toLowerCase()}`}
                          onClick={() => setSelectedOrder(order)}
                        >
                          <div>
                            <strong>Order #{order.id}</strong>
                            <span>{order.transferContent}</span>
                          </div>
                          <div className="history-side">
                            <span className={`status-pill status-pill--${order.status.toLowerCase()}`}>{order.status}</span>
                            <small>{formatCurrency(order.totalAmount)}</small>
                          </div>
                        </button>
                      ))
                    )}
                  </div>
                </div>
              </section>
            </>
          )}
        </section>
      </main>
    </div>
  );
}

async function fetchTickets(authenticatedFetch, setTickets, setStatusMessage, setIsLoadingTickets) {
  setIsLoadingTickets(true);
  try {
    const response = await authenticatedFetch('/ticket/get');
    if (!response.ok) {
      throw new Error('Khong tai duoc danh sach ve');
    }
    const data = await response.json();
    setTickets(data);
    setStatusMessage('Da tai danh sach ve thanh cong.');
  } catch (error) {
    setStatusMessage(error.message);
  } finally {
    setIsLoadingTickets(false);
  }
}

async function fetchOrders(authenticatedFetch, userId, setOrders) {
  const response = await authenticatedFetch(`/api/orders/user/${userId}`);
  if (!response.ok) {
    return [];
  }
  const data = await response.json();
  const normalizedOrders = data.map(normalizeOrder);
  setOrders(normalizedOrders);
  return normalizedOrders;
}

function refreshTickets(authenticatedFetch, setTickets, setIsLoadingTickets) {
  fetchTickets(authenticatedFetch, setTickets, () => {}, setIsLoadingTickets);
}

function normalizeOrder(order) {
  const orderId = order.orderId ?? order.id;
  const createdAt = order.createdAt || new Date().toISOString();
  const qrExpiresAt = order.qrExpiresAt || new Date(new Date(createdAt).getTime() + QR_TIMEOUT_SECONDS * 1000).toISOString();
  const status = order.status || 'PENDING';

  return {
    ...order,
    id: orderId,
    orderId,
    createdAt,
    qrExpiresAt,
    status,
    qrImageUrl: status === 'PENDING' ? (order.qrImageUrl || buildQrUrl(order.totalAmount, order.transferContent)) : '',
  };
}

function upsertOrder(currentOrders, nextOrder) {
  return [nextOrder, ...currentOrders.filter((order) => order.id !== nextOrder.id)];
}

function buildQrUrl(amount, transferContent) {
  if (!amount || !transferContent) {
    return '';
  }

  const paymentContent = encodeURIComponent(`webbongda${transferContent}webbongda`);
  return `https://qr.sepay.vn/img?acc=VQRQAIBQI9768&bank=MBBank&amount=${Math.round(amount)}&des=${paymentContent}&template=compact`;
}

function formatCurrency(amount) {
  return new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND',
    maximumFractionDigits: 0,
  }).format(amount || 0);
}

function formatCountdown(totalSeconds) {
  const minutes = String(Math.floor(totalSeconds / 60)).padStart(2, '0');
  const seconds = String(totalSeconds % 60).padStart(2, '0');
  return `${minutes}:${seconds}`;
}

function decodeToken(rawToken) {
  if (!rawToken) {
    return null;
  }

  try {
    const base64Url = rawToken.split('.')[1];
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    const jsonPayload = decodeURIComponent(
      atob(base64)
        .split('')
        .map((char) => `%${`00${char.charCodeAt(0).toString(16)}`.slice(-2)}`)
        .join('')
    );

    return JSON.parse(jsonPayload);
  } catch {
    return null;
  }
}

export default App;
