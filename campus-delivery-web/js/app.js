// ==================== 全局状态 ====================
let currentPage = 'login';
let selectedMerchantId = null;
let selectedAddressId = null;
let rating = 5;
let reviewOrderId = null;
let isLoginTab = 0;
let pageStack = [];
let adminTab = 'dashboard'; // dashboard | merchants | dishes

// ==================== 图片工具 ====================
function imgUrl(url) { return url ? BASE_URL + url : ''; }

// HTML属性安全转义
function esc(s) { return (s || '').replace(/\\/g, '\\\\').replace(/'/g, "\\'").replace(/"/g, '&quot;'); }

// 上传图片（点击触发文件选择）
function uploadImage(callback, accept = 'image/*') {
  const input = document.createElement('input');
  input.type = 'file';
  input.accept = accept;
  input.onchange = async function() {
    if (!this.files.length) return;
    const fd = new FormData();
    fd.append('file', this.files[0]);
    try {
      const data = await api.upload('/upload/single', fd);
      callback(data.url, data.name);
      toast('上传成功');
    } catch (e) { toast(e.message); }
  };
  input.click();
}

// 商家Logo上传回调
function onMerchantLogoUploaded(url) {
  merchantLogoUrl = url;
  document.getElementById('mf-preview').innerHTML = '<img src="' + imgUrl(url) + '" class="upload-preview" alt="商家Logo">';
  document.getElementById('mf-upload-btn').textContent = '更换Logo';
}

// 菜品图片上传回调
function onDishImageUploaded(url) {
  dishImageUrl = url;
  document.getElementById('df-preview').innerHTML = '<img src="' + imgUrl(url) + '" class="upload-preview" alt="菜品图片">';
  document.getElementById('df-upload-btn').textContent = '更换图片';
}

// ==================== 页面导航 ====================
function showPage(page, push = true) {
  if (!localStorage.getItem('token') && page !== 'login') {
    showPage('login', false);
    return;
  }
  if (push && currentPage !== page) {
    pageStack.push(currentPage);
  }
  document.querySelectorAll('[id^="page-"]').forEach(el => el.classList.add('hidden'));
  const el = document.getElementById('page-' + page);
  if (el) el.classList.remove('hidden');
  currentPage = page;

  const tabPages = ['index', 'orders', 'chat', 'cart', 'user'];
  document.getElementById('tabbar').style.display = tabPages.includes(page) ? 'flex' : 'none';

  document.querySelectorAll('#tabbar .tab').forEach((t, i) => {
    const tabs = ['index', 'orders', 'chat', 'cart', 'user'];
    t.classList.toggle('active', tabs[i] === page);
  });

  if (page === 'index') loadMerchants();
  if (page === 'orders') loadOrders();
  if (page === 'cart') loadCart();
  if (page === 'chat') loadChat();
  if (page === 'user') loadUserInfo();
}

function historyBack() {
  const prev = pageStack.pop();
  if (prev) showPage(prev, false);
}

// ==================== Toast ====================
function toast(msg) {
  const t = document.createElement('div');
  t.className = 'toast';
  t.textContent = msg;
  document.body.appendChild(t);
  setTimeout(() => t.remove(), 2000);
}

// ==================== 登录 ====================
function switchLoginTab(idx) {
  isLoginTab = idx;
  document.querySelectorAll('.login-tab').forEach((t, i) => t.classList.toggle('active', i === idx));
  document.getElementById('sms-login').classList.toggle('hidden', idx !== 0);
  document.getElementById('wx-login').classList.toggle('hidden', idx !== 1);
}

async function sendSmsCode() {
  const phone = document.getElementById('login-phone').value;
  if (!/^1\d{10}$/.test(phone)) { toast('请输入正确的手机号'); return; }
  const btn = document.getElementById('send-code-btn');
  btn.disabled = true;
  let sec = 60;
  btn.textContent = sec + 's';
  const timer = setInterval(() => { sec--; btn.textContent = sec + 's'; if (sec <= 0) { clearInterval(timer); btn.disabled = false; btn.textContent = '获取验证码'; } }, 1000);
  try { await api.get('/user/sms/send', { phone }); toast('验证码已发送'); }
  catch { btn.disabled = false; btn.textContent = '获取验证码'; clearInterval(timer); }
}

async function smsLogin() {
  const phone = document.getElementById('login-phone').value;
  const code = document.getElementById('login-code').value;
  if (!phone || !code) { toast('请填写完整'); return; }
  try {
    const data = await api.post('/user/sms/login', { phone, code });
    localStorage.setItem('token', data.token);
    showPage('index', false);
  } catch (e) { toast(e.message); }
}

async function wechatLogin() {
  const code = prompt('请输入微信临时code（测试可用任意值）:', 'test_code');
  if (!code) return;
  try {
    const data = await api.post('/user/login', { code });
    localStorage.setItem('token', data.token);
    showPage('index', false);
  } catch (e) { toast(e.message); }
}

function logout() {
  localStorage.removeItem('token');
  showPage('login', false);
  pageStack = [];
}

// ==================== 首页 ====================
async function loadMerchants() {
  const list = document.getElementById('merchant-list');
  try {
    const data = await api.get('/merchant/open');
    if (!data.length) { list.innerHTML = '<div class="empty">暂无营业商家</div>'; return; }
    list.innerHTML = data.map(m => {
      const logoUrl = imgUrl(m.logo);
      const imgHtml = logoUrl
        ? `<img src="${logoUrl}" class="item-img" alt="${m.name}" onerror="this.style.display='none';this.nextElementSibling.style.display='flex'"><div class="item-img-fallback" style="background:#ffe0cc;display:none;align-items:center;justify-content:center;font-size:30px">🍽️</div>`
        : `<div class="item-img" style="background:#ffe0cc;display:flex;align-items:center;justify-content:center;font-size:30px">🍽️</div>`;
      return `
      <div class="card" onclick="goMerchant(${m.id})">
        <div class="item-row">
          ${imgHtml}
          <div class="item-info">
            <div class="item-name">${m.name}</div>
            <div class="item-desc">${m.description || '暂无简介'}</div>
            <div style="font-size:12px;color:#999">起送¥${m.minDelivery || 0}  |  配送¥${m.deliveryFee || 0}</div>
          </div>
        </div>
      </div>`;
    }).join('');
  } catch { list.innerHTML = '<div class="empty">加载失败</div>'; }
}

async function searchMerchants() {
  const kw = document.getElementById('search-keyword').value.trim();
  const list = document.getElementById('merchant-list');
  if (!kw) { loadMerchants(); return; }
  try {
    const data = await api.get('/merchant/search', { keyword: kw, page: 0, size: 20 });
    const merchants = data.content || data;
    if (!merchants.length) { list.innerHTML = '<div class="empty">未找到商家</div>'; return; }
    list.innerHTML = merchants.map(m => {
      const logoUrl = imgUrl(m.logo);
      const imgHtml = logoUrl
        ? `<img src="${logoUrl}" class="item-img" alt="${m.name}" onerror="this.style.display='none';this.nextElementSibling.style.display='flex'"><div class="item-img-fallback" style="background:#ffe0cc;display:none;align-items:center;justify-content:center;font-size:30px">🍽️</div>`
        : `<div class="item-img" style="background:#ffe0cc;display:flex;align-items:center;justify-content:center;font-size:30px">🍽️</div>`;
      return `
      <div class="card" onclick="goMerchant(${m.id})">
        <div class="item-row">
          ${imgHtml}
          <div class="item-info">
            <div class="item-name">${m.name}</div>
            <div class="item-desc">${m.description || ''}</div>
          </div>
        </div>
      </div>`;
    }).join('');
  } catch { list.innerHTML = '<div class="empty">搜索失败</div>'; }
}

// ==================== 商家详情 ====================
let curMerchant = null;
async function goMerchant(id) {
  selectedMerchantId = id;
  curMerchant = await api.get('/merchant/' + id);
  document.getElementById('merchant-name').textContent = curMerchant.name;
  loadCategories(id);
  showPage('merchant');
}

async function loadCategories(mid) {
  const categories = await api.get('/merchant/' + mid + '/categories');
  const nav = document.getElementById('cate-nav');
  nav.innerHTML = categories.map((c, i) =>
    `<div style="padding:14px 10px;text-align:center;cursor:pointer;font-size:13px;${i===0?'color:#ff6b35;background:#fff5f0;border-left:3px solid #ff6b35':''}"
         onclick="loadDishes(${c.id}, this)">${c.name}</div>`
  ).join('');
  if (categories.length) loadDishes(categories[0].id, nav.firstChild);
}

async function loadDishes(cateId, el) {
  const nav = document.getElementById('cate-nav');
  nav.querySelectorAll('div').forEach(d => d.style.cssText = 'padding:14px 10px;text-align:center;cursor:pointer;font-size:13px');
  if (el) el.style.cssText = 'padding:14px 10px;text-align:center;cursor:pointer;font-size:13px;color:#ff6b35;background:#fff5f0;border-left:3px solid #ff6b35';
  const data = await api.get('/merchant/' + selectedMerchantId + '/dishes', { page: 0, size: 100 });
  const dishes = (data.content || data).filter(d => d.categoryId === cateId);
  document.getElementById('dish-list').innerHTML = dishes.length ? dishes.map(d => {
    const dishImgUrl = imgUrl(d.image);
    const imgHtml = dishImgUrl
      ? `<img src="${dishImgUrl}" class="item-img" alt="${d.name}" onerror="this.style.display='none';this.nextElementSibling.style.display='flex'"><div class="item-img-fallback" style="background:#ffe0cc;display:none;align-items:center;justify-content:center;font-size:24px">🍜</div>`
      : `<div class="item-img" style="background:#ffe0cc;display:flex;align-items:center;justify-content:center;font-size:24px">🍜</div>`;
    return `
    <div class="card" style="margin:0 0 10px">
      <div class="item-row" style="border:none;padding:0">
        ${imgHtml}
        <div class="item-info">
          <div class="item-name">${d.name}</div>
          <div class="item-desc">${d.description || ''}</div>
          <div class="item-bottom">
            <span class="item-price">¥${d.price}</span>
            ${d.stock > 0 ? `<button class="add-btn" onclick="addToCart(${d.id})">+</button>` : '<span style="color:#999;font-size:12px">售罄</span>'}
          </div>
        </div>
      </div>
    </div>`;
  }).join('') : '<div class="empty">暂无菜品</div>';
  loadCartCount();
}

async function addToCart(dishId) {
  try { await api.post('/cart/add', { dishId, quantity: 1 }); toast('已加入购物车'); loadCartCount(); }
  catch (e) { toast(e.message); }
}

async function loadCartCount() {
  try { const data = await api.get('/cart'); document.getElementById('cart-count').textContent = data.count || 0; }
  catch {}
}

function goToCheckout() { showPage('cart'); }

// ==================== 购物车 ====================
async function loadCart() {
  try {
    const data = await api.get('/cart');
    const items = data.items || [];
    document.getElementById('cart-items').innerHTML = items.length ? items.map(item => {
      const dishImgUrl = imgUrl(item.dishImage);
      const imgHtml = dishImgUrl
        ? `<img src="${dishImgUrl}" class="item-img" alt="${item.dishName}" onerror="this.style.display='none';this.nextElementSibling.style.display='flex'"><div class="item-img-fallback" style="background:#ffe0cc;display:none;align-items:center;justify-content:center;font-size:24px">🍜</div>`
        : `<div class="item-img" style="background:#ffe0cc;display:flex;align-items:center;justify-content:center;font-size:24px">🍜</div>`;
      return `
      <div class="card">
        <div class="item-row">
          ${imgHtml}
          <div class="item-info">
            <div class="item-name">${item.dishName}</div>
            <div class="item-price">¥${item.price}</div>
          </div>
          <div class="qty-ctrl">
            <button class="qty-btn" onclick="changeQty(${item.id}, ${item.quantity - 1})">-</button>
            <span class="qty-num">${item.quantity}</span>
            <button class="qty-btn" onclick="changeQty(${item.id}, ${item.quantity + 1})">+</button>
          </div>
        </div>
      </div>`;
    }).join('') : '<div class="empty">购物车为空</div>';
    document.getElementById('cart-total').textContent = (data.total || 0).toFixed(2);
  } catch { document.getElementById('cart-items').innerHTML = '<div class="empty">加载失败</div>'; }
}

async function changeQty(cartItemId, qty) {
  if (qty <= 0) { try { await api.delete('/cart/' + cartItemId); loadCart(); } catch {} }
  else { try { await api.put('/cart/' + cartItemId, { quantity: qty }); loadCart(); } catch {} }
}

async function clearCart() {
  if (!confirm('确定清空购物车？')) return;
  try { await api.delete('/cart/clear'); loadCart(); toast('已清空'); } catch {}
}

async function createOrder() {
  const cartData = await api.get('/cart');
  if (!cartData.items || !cartData.items.length) { toast('购物车为空'); return; }
  document.getElementById('checkout-total').textContent = (cartData.total || 0).toFixed(2);
  loadDefaultAddress();
  showPage('checkout');
}

async function loadDefaultAddress() {
  try { const addr = await api.get('/address/default'); if (addr) { selectedAddressId = addr.id; document.getElementById('checkout-addr').textContent = addr.province + addr.city + addr.district + ' ' + addr.detail; } } catch {}
}

async function submitOrder() {
  if (!selectedAddressId) { toast('请选择地址'); return; }
  const remark = document.getElementById('checkout-remark').value;
  try { await api.post('/order', { merchantId: 1, addressId: selectedAddressId, deliveryFee: 0, remark }); toast('下单成功'); showPage('orders'); }
  catch (e) { toast(e.message); }
}

// ==================== 订单 ====================
async function loadOrders() {
  const div = document.getElementById('order-list');
  try {
    const data = await api.get('/order/my', { page: 0, size: 50 });
    const orders = data.content || data;
    if (!orders.length) { div.innerHTML = '<div class="empty">暂无订单</div>'; return; }
    div.innerHTML = orders.map(o => `
      <div class="card" style="cursor:pointer" onclick="goOrderDetail(${o.id})">
        <div style="display:flex;justify-content:space-between;margin-bottom:8px">
          <span style="font-size:12px;color:#999">${o.orderNo}</span>
          <span class="tag tag-${o.status.toLowerCase()}">${statusText(o.status)}</span>
        </div>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>¥${o.totalAmount}</span>
          <span style="font-size:12px;color:#999">${o.createTime ? o.createTime.substring(0,16) : ''}</span>
        </div>
        ${o.status === 'PENDING' ? '<button class="btn btn-primary" style="width:auto;padding:6px 16px;font-size:12px;margin-top:8px" onclick="event.stopPropagation();payOrder('+o.id+')">去支付</button>' : ''}
      </div>
    `).join('');
  } catch { div.innerHTML = '<div class="empty">加载失败</div>'; }
}

async function payOrder(id) { try { await api.put('/order/' + id + '/pay'); toast('支付成功'); loadOrders(); } catch (e) { toast(e.message); } }

async function goOrderDetail(id) {
  try {
    const data = await api.get('/order/' + id);
    const o = data.order; const items = data.items || []; const addr = data.address;
    document.getElementById('order-detail-content').innerHTML = `
      <div class="card"><div style="text-align:center;font-size:18px;font-weight:bold;color:#ff6b35">${statusText(o.status)}</div></div>
      <div class="card"><p>订单号: ${o.orderNo}</p><p style="margin-top:6px">时间: ${o.createTime ? o.createTime.substring(0,16) : ''}</p>${addr ? `<p style="margin-top:6px">地址: ${addr.province}${addr.city}${addr.district} ${addr.detail}</p>` : ''}</div>
      <div class="card">
        ${items.map(i => `<div class="item-row"><div class="item-img" style="font-size:24px;display:flex;align-items:center;justify-content:center">🍜</div><div class="item-info"><div class="item-name">${i.dishName}</div><div class="item-price">¥${i.price} x ${i.quantity}</div></div></div>`).join('')}
        <p style="text-align:right;font-weight:bold;font-size:16px;margin-top:10px">合计: ¥${o.totalAmount}</p>
      </div>
      ${o.status === 'COMPLETED' ? '<button class="btn btn-primary" onclick="goReview('+o.id+')">去评价</button>' : ''}
    `;
    showPage('order-detail');
  } catch (e) { toast(e.message); }
}

function statusText(s) { const m = { PENDING: '待付款', PAID: '已付款', PREPARING: '制作中', DELIVERING: '配送中', COMPLETED: '已完成', CANCELLED: '已取消' }; return m[s] || s; }

// ==================== 地址 ====================
async function loadAddresses() {
  try {
    const list = await api.get('/address');
    document.getElementById('address-list').innerHTML = list.length ? list.map(a => `
      <div class="card" onclick="selectAddress(${a.id})"><p><strong>${a.contactName}</strong> <span style="color:#999;margin-left:10px">${a.contactPhone}</span> ${a.isDefault ? '<span class="tag tag-paid">默认</span>' : ''}</p><p style="color:#666;margin-top:6px">${a.province}${a.city}${a.district} ${a.detail}</p><div style="margin-top:10px;text-align:right">${!a.isDefault ? '<button class="btn btn-gray" style="width:auto;padding:4px 12px;font-size:12px;margin-right:8px" onclick="event.stopPropagation();setDefaultAddr('+a.id+')">默认</button>' : ''}<button class="btn btn-gray" style="width:auto;padding:4px 12px;font-size:12px;margin-right:8px" onclick="event.stopPropagation();editAddr(\'${a.id}\',\'${a.contactName}\',\'${a.contactPhone}\',\'${a.province||''}\',\'${a.city||''}\',\'${a.district||''}\',\'${a.detail}\')">编辑</button><button class="btn btn-danger" style="width:auto;padding:4px 12px;font-size:12px" onclick="event.stopPropagation();deleteAddr(${a.id})">删除</button></div></div>
    `).join('') : '<div class="empty">暂无地址</div>';
  } catch {}
}

function selectAddress(id) { selectedAddressId = id; api.get('/address/' + id).then(addr => { document.getElementById('checkout-addr').textContent = addr.province + addr.city + addr.district + ' ' + addr.detail; historyBack(); }); }
async function setDefaultAddr(id) { try { await api.put('/address/' + id + '/default'); loadAddresses(); } catch {} }
async function deleteAddr(id) { if (!confirm('确定删除？')) return; try { await api.delete('/address/' + id); loadAddresses(); } catch {} }

function showAddressForm() {
  document.getElementById('addr-form-title').textContent = '新增地址';
  ['addr-name','addr-phone','addr-region','addr-detail'].forEach(id => document.getElementById(id).value = '');
  document.getElementById('page-address-form').dataset.editId = '';
  showPage('address-form');
}

function editAddr(id, name, phone, region, detail) {
  document.getElementById('addr-form-title').textContent = '编辑地址';
  document.getElementById('addr-name').value = name; document.getElementById('addr-phone').value = phone;
  document.getElementById('addr-region').value = region; document.getElementById('addr-detail').value = detail;
  document.getElementById('page-address-form').dataset.editId = id;
  showPage('address-form');
}

async function saveAddress() {
  const name = document.getElementById('addr-name').value; const phone = document.getElementById('addr-phone').value;
  const region = document.getElementById('addr-region').value; const detail = document.getElementById('addr-detail').value;
  if (!name || !phone || !detail) { toast('请填写完整'); return; }
  const parts = region.split(/[\s\/]+/);
  const addr = { contactName: name, contactPhone: phone, province: parts[0] || '', city: parts[1] || '', district: parts[2] || '', detail };
  const editId = document.getElementById('page-address-form').dataset.editId;
  try { if (editId) { await api.put('/address/' + editId, addr); } else { await api.post('/address', addr); } toast('保存成功'); showPage('address'); }
  catch (e) { toast(e.message); }
}

// ==================== AI聊天 ====================
async function loadChat() {
  try { const welcome = await api.get('/chat/welcome'); document.getElementById('chat-welcome').textContent = welcome; } catch {}
  document.getElementById('quick-tags').innerHTML = ['怎么下单点餐？','配送费多少？','如何取消订单？','骑手怎么注册？'].map(q => `<span onclick="quickChat('${q}')">${q}</span>`).join('');
}
function quickChat(q) { document.getElementById('chat-input').value = q; sendChat(); }

async function sendChat() {
  const input = document.getElementById('chat-input'); const content = input.value.trim();
  if (!content) return;
  const list = document.getElementById('chat-list');
  list.innerHTML += `<div class="chat-msg user"><div class="chat-bubble user">${content}</div><div class="chat-avatar">👤</div></div>`;
  input.value = ''; list.scrollTop = list.scrollHeight;
  try {
    const reply = await api.post('/chat/send', { content });
    list.innerHTML += `<div class="chat-msg ai"><div class="chat-avatar">🤖</div><div class="chat-bubble ai">${reply}</div></div>`;
    list.scrollTop = list.scrollHeight;
  } catch (e) { toast('发送失败'); }
}

// ==================== 评价 ====================
function goReview(orderId) { reviewOrderId = orderId; rating = 5; updateStars(); document.getElementById('review-content').value = ''; showPage('review'); }
function setRating(r) { rating = r; updateStars(); }
function updateStars() { for (let i = 1; i <= 5; i++) { document.getElementById('star' + i).style.color = i <= rating ? '#ff9800' : '#ddd'; } }
async function submitReview() {
  const content = document.getElementById('review-content').value.trim();
  if (!content) { toast('请输入评价内容'); return; }
  try { await api.post('/review', { orderId: reviewOrderId, rating, content }); toast('评价成功'); showPage('orders'); }
  catch (e) { toast(e.message); }
}

// ==================== 用户 ====================
async function loadUserInfo() {
  try {
    const user = await api.get('/user/info');
    document.getElementById('user-nickname').textContent = user.nickname || '用户';
    document.getElementById('user-phone').textContent = user.phone || '未绑定';
    document.getElementById('user-role').textContent = user.role === 'ADMIN' ? '管理员' : user.role === 'RIDER' ? '骑手' : '普通用户';
    document.getElementById('admin-entry').style.display = user.role === 'ADMIN' ? 'block' : 'none';
  } catch {}
}

// ==================== 骑手 ====================
async function loadRider() {
  const div = document.getElementById('rider-content');
  try {
    const rider = await api.get('/rider/info');
    div.innerHTML = `<div class="card"><p>姓名: ${rider.realName}</p><p>状态: ${rider.status}</p><p>手机: ${rider.phone}</p></div><button class="btn btn-primary" onclick="riderAction('${rider.status === 'OFFLINE' ? 'IDLE' : 'OFFLINE'}')">${rider.status === 'OFFLINE' ? '上线接单' : '下线休息'}</button>`;
  } catch {
    div.innerHTML = `<div class="card"><div class="input-group"><div class="form-label">真实姓名</div><input class="input" id="rider-name"></div><div class="input-group"><div class="form-label">手机号</div><input class="input" id="rider-phone"></div><button class="btn btn-primary" onclick="registerRider()">注册骑手</button></div>`;
  }
}
async function registerRider() {
  const name = document.getElementById('rider-name').value; const phone = document.getElementById('rider-phone').value;
  if (!name || !phone) { toast('请填写完整'); return; }
  try { await api.post('/rider/register', { realName: name, phone }); toast('注册成功'); loadRider(); } catch (e) { toast(e.message); }
}
async function riderAction(status) { try { await api.put('/rider/status', { status }); toast('状态已更新'); loadRider(); } catch (e) { toast(e.message); } }

// ==================== 后台管理 ====================
function switchAdminTab(tab) {
  adminTab = tab;
  document.querySelectorAll('.admin-tab').forEach(t => t.classList.toggle('active', t.dataset.tab === tab));
  loadAdmin();
}

let editingMerchantId = null;
let editingDishId = null;
let merchantLogoUrl = '';
let dishImageUrl = '';

async function loadAdmin() {
  const div = document.getElementById('admin-content');
  if (adminTab === 'dashboard') {
    try {
      const dashboard = await api.get('/admin/dashboard');
      div.innerHTML = `
        <div class="admin-tabs">
          <span class="admin-tab active" data-tab="dashboard" onclick="switchAdminTab('dashboard')">数据面板</span>
          <span class="admin-tab" data-tab="merchants" onclick="switchAdminTab('merchants')">商家管理</span>
          <span class="admin-tab" data-tab="dishes" onclick="switchAdminTab('dishes')">菜品管理</span>
          <span class="admin-tab" data-tab="orders" onclick="switchAdminTab('orders')">订单管理</span>
        </div>
        <div class="stats-grid">
          <div class="stat-item"><span class="stat-num">${dashboard.userCount}</span>用户</div>
          <div class="stat-item"><span class="stat-num">${dashboard.merchantCount}</span>商家</div>
          <div class="stat-item"><span class="stat-num">${dashboard.riderCount}</span>骑手</div>
          <div class="stat-item"><span class="stat-num">${dashboard.pendingOrders}</span>待处理</div>
          <div class="stat-item"><span class="stat-num">${dashboard.deliveringOrders}</span>配送中</div>
          <div class="stat-item"><span class="stat-num">${dashboard.completedOrders}</span>已完成</div>
        </div>
      `;
    } catch {}
  } else if (adminTab === 'merchants') {
    await loadAdminMerchants(div);
  } else if (adminTab === 'dishes') {
    await loadAdminDishes(div);
  } else if (adminTab === 'orders') {
    await loadAdminOrders(div);
  }
}

async function loadAdminMerchants(div) {
  try {
    const data = await api.get('/merchant', { page: 0, size: 50 });
    const merchants = data.content || data;
    div.innerHTML = `
      <div class="admin-tabs">
        <span class="admin-tab" data-tab="dashboard" onclick="switchAdminTab('dashboard')">数据面板</span>
        <span class="admin-tab active" data-tab="merchants" onclick="switchAdminTab('merchants')">商家管理</span>
        <span class="admin-tab" data-tab="dishes" onclick="switchAdminTab('dishes')">菜品管理</span>
        <span class="admin-tab" data-tab="orders" onclick="switchAdminTab('orders')">订单管理</span>
      </div>
      <div style="margin-top:16px"><button class="btn btn-primary" onclick="showMerchantForm()">+ 新增商家</button></div>
      <div id="merchant-form-area"></div>
      <div style="margin-top:12px">${merchants.map(m => {
        const logoUrl = imgUrl(m.logo);
        return `<div class="card" style="display:flex;justify-content:space-between;align-items:center">
          <div style="display:flex;align-items:center;gap:10px">
            ${logoUrl ? `<img src="${logoUrl}" alt="${m.name}" style="width:40px;height:40px;object-fit:cover;border-radius:6px" onerror="this.src=''">` : '<div style="width:40px;height:40px;background:#ffe0cc;border-radius:6px;display:flex;align-items:center;justify-content:center;font-size:20px">🍽️</div>'}
            <div><strong>${m.name}</strong><p style="font-size:12px;color:#999">${m.status===1?'营业中':'已关闭'} | 起送¥${m.minDelivery}</p></div>
          </div>
          <div>
            <button class="btn btn-gray" style="width:auto;padding:4px 12px;font-size:12px;margin-right:4px" onclick="editMerchantForm('${m.id}','${esc(m.name)}','${esc(m.logo||'')}','${esc(m.phone||'')}','${esc(m.description||'')}','${esc(m.openingTime||'')}','${esc(m.closingTime||'')}',${m.minDelivery||0},${m.deliveryFee||0},${m.status})">编辑</button>
          </div>
        </div>`;
      }).join('')}</div>
    `;
  } catch { div.innerHTML = '<div class="empty">加载失败</div>'; }
}

function showMerchantForm() {
  editingMerchantId = null; merchantLogoUrl = '';
  document.getElementById('merchant-form-area').innerHTML = getMerchantFormHtml('新增商家');
  loadMerchantCategories();
}

function editMerchantForm(id, name, logo, phone, desc, openTime, closeTime, minDel, delFee, status) {
  editingMerchantId = id; merchantLogoUrl = logo || '';
  document.getElementById('merchant-form-area').innerHTML = getMerchantFormHtml('编辑商家');
  document.getElementById('mf-name').value = name;
  document.getElementById('mf-phone').value = phone || '';
  document.getElementById('mf-desc').value = desc || '';
  document.getElementById('mf-open').value = openTime || '';
  document.getElementById('mf-close').value = closeTime || '';
  document.getElementById('mf-min').value = minDel || 0;
  document.getElementById('mf-fee').value = delFee || 0;
  document.getElementById('mf-status').value = status || 1;
  document.getElementById('mf-upload-btn').textContent = logo ? '更换Logo' : '上传Logo';
  loadMerchantCategories();
}

function getMerchantFormHtml(title) {
  const preview = merchantLogoUrl ? `<img src="${imgUrl(merchantLogoUrl)}" class="upload-preview" alt="商家Logo">` : '';
  return `
    <div class="card" style="margin-top:12px">
      <h4 style="margin-bottom:12px">${title}</h4>
      <div class="upload-area" onclick="uploadImage(onMerchantLogoUploaded, 'image/*')">
        <div id="mf-preview">${preview || '<span style="font-size:40px">🍽️</span><p>点击上传Logo</p>'}</div>
        <button type="button" class="btn btn-gray" id="mf-upload-btn" style="width:auto;padding:4px 12px;font-size:12px;margin-top:4px">上传Logo</button>
      </div>
      <div class="form-label">商家名称</div><input class="input" id="mf-name">
      <div class="form-label">电话</div><input class="input" id="mf-phone">
      <div class="form-label">简介</div><textarea class="input" id="mf-desc" rows="2" style="resize:none;height:60px"></textarea>
      <div class="form-label">营业时间</div>
      <div style="display:flex;gap:8px;align-items:center">
        <input class="input" id="mf-open" placeholder="开始 如 08:00" style="flex:1">
        <span>—</span>
        <input class="input" id="mf-close" placeholder="结束 如 22:00" style="flex:1">
      </div>
      <div class="form-label">起送价 / 配送费</div>
      <div style="display:flex;gap:8px">
        <input class="input" id="mf-min" placeholder="起送价" style="flex:1" type="number" step="0.01">
        <input class="input" id="mf-fee" placeholder="配送费" style="flex:1" type="number" step="0.01">
      </div>
      <div class="form-label">状态</div>
      <select class="input" id="mf-status"><option value="1">营业中</option><option value="0">已关闭</option></select>
      ${editingMerchantId ? '<div class="form-label" style="margin-top:12px">分类管理</div><div id="mf-categories"></div>' : '<p style="color:#999;font-size:12px;margin-top:8px">保存后可管理分类</p>'}
      <div style="margin-top:12px">
        <button class="btn btn-primary" onclick="saveMerchant()">保存商家</button>
        ${editingMerchantId ? '<button class="btn btn-danger" style="margin-left:8px" onclick="deleteMerchant('+editingMerchantId+')">删除商家</button>' : ''}
      </div>
    </div>`;
}

async function saveMerchant() {
  const m = {
    name: document.getElementById('mf-name').value,
    logo: merchantLogoUrl,
    phone: document.getElementById('mf-phone').value,
    description: document.getElementById('mf-desc').value,
    openingTime: document.getElementById('mf-open').value,
    closingTime: document.getElementById('mf-close').value,
    minDelivery: parseFloat(document.getElementById('mf-min').value) || 0,
    deliveryFee: parseFloat(document.getElementById('mf-fee').value) || 0,
    status: parseInt(document.getElementById('mf-status').value)
  };
  if (!m.name) { toast('请填写商家名称'); return; }
  try {
    if (editingMerchantId) { await api.put('/merchant/' + editingMerchantId, m); } else { await api.post('/merchant', m); }
    toast('保存成功');
    switchAdminTab('merchants');
  } catch (e) { toast(e.message); }
}

async function deleteMerchant(id) {
  if (!confirm('确定删除该商家和所有菜品？')) return;
  try { await api.delete('/merchant/' + id); toast('已删除'); switchAdminTab('merchants'); } catch (e) { toast(e.message); }
}

let adminMerchantSelect = null;
async function loadAdminDishes(div) {
  let dishListHtml = '';
  try {
    const mers = await api.get('/merchant', { page: 0, size: 50 });
    const merchants = mers.content || mers;
    if (!adminMerchantSelect) adminMerchantSelect = merchants[0]?.id || null;
    dishListHtml = merchants.map(m => `<option value="${m.id}" ${m.id===adminMerchantSelect?'selected':''}>${m.name}</option>`).join('');

    div.innerHTML = `
      <div class="admin-tabs">
        <span class="admin-tab" data-tab="dashboard" onclick="switchAdminTab('dashboard')">数据面板</span>
        <span class="admin-tab" data-tab="merchants" onclick="switchAdminTab('merchants')">商家管理</span>
        <span class="admin-tab active" data-tab="dishes" onclick="switchAdminTab('dishes')">菜品管理</span>
        <span class="admin-tab" data-tab="orders" onclick="switchAdminTab('orders')">订单管理</span>
      </div>
      <div style="margin-top:16px">
        <select class="input" id="admin-merchant-select" onchange="adminMerchantSelect=parseInt(this.value);loadAdminDishList()">${dishListHtml}</select>
        <button class="btn btn-primary" style="margin-top:8px" onclick="showDishForm()">+ 新增菜品</button>
      </div>
      <div id="dish-form-area"></div>
      <div id="dish-list-admin" style="margin-top:12px"></div>
    `;

    if (adminMerchantSelect) loadAdminDishList();
  } catch { div.innerHTML = '<div class="empty">加载失败</div>'; }
}

async function loadAdminDishList() {
  const mid = adminMerchantSelect;
  if (!mid) return;
  try {
    const data = await api.get('/merchant/' + mid + '/dishes', { page: 0, size: 200 });
    const dishes = data.content || data;
    document.getElementById('dish-list-admin').innerHTML = dishes.length ? dishes.map(d => {
      const dishImgUrl = imgUrl(d.image);
      return `<div class="card" style="display:flex;justify-content:space-between;align-items:center">
        <div style="display:flex;align-items:center;gap:10px">
          ${dishImgUrl ? `<img src="${dishImgUrl}" alt="${d.name}" style="width:40px;height:40px;object-fit:cover;border-radius:6px" onerror="this.src=''">` : '<div style="width:40px;height:40px;background:#ffe0cc;border-radius:6px;display:flex;align-items:center;justify-content:center;font-size:16px">🍜</div>'}
          <div><strong>${d.name}</strong><p style="font-size:12px;color:#999">¥${d.price} | 库存${d.stock} | ${d.status===1?'上架':'下架'}</p></div>
        </div>
        <div>
          <button class="btn btn-gray" style="width:auto;padding:4px 12px;font-size:12px" onclick="editDishForm(${d.id},'${esc(d.name)}','${esc(d.image||'')}',${d.categoryId||0},'${esc(d.description||'')}',${d.price},${d.stock},${d.status})">编辑</button>
          <button class="btn btn-danger" style="width:auto;padding:4px 12px;font-size:12px;margin-left:4px" onclick="deleteDish(${d.id})">删除</button>
        </div>
      </div>`;
    }).join('') : '<div class="empty">暂无菜品</div>';
  } catch {}
}

function showDishForm() {
  editingDishId = null; dishImageUrl = '';
  document.getElementById('dish-form-area').innerHTML = getDishFormHtml('新增菜品');
  loadDishCategories();
}

async function editDishForm(id, name, image, catId, desc, price, stock, status) {
  editingDishId = id; dishImageUrl = image || '';
  document.getElementById('dish-form-area').innerHTML = getDishFormHtml('编辑菜品');
  document.getElementById('df-name').value = name;
  document.getElementById('df-desc').value = desc || '';
  document.getElementById('df-price').value = price;
  document.getElementById('df-stock').value = stock;
  document.getElementById('df-status').value = status;
  document.getElementById('df-upload-btn').textContent = image ? '更换图片' : '上传图片';
  await loadDishCategories();
  if (catId) document.getElementById('df-category').value = catId;
}

async function loadDishCategories() {
  const select = document.getElementById('df-category');
  if (!select || !adminMerchantSelect) return;
  try {
    const cats = await api.get('/merchant/' + adminMerchantSelect + '/categories');
    select.innerHTML = cats.map(c => `<option value="${c.id}">${c.name}</option>`).join('');
  } catch {}
}

function getDishFormHtml(title) {
  const preview = dishImageUrl ? `<img src="${imgUrl(dishImageUrl)}" class="upload-preview" alt="菜品图片">` : '';
  return `
    <div class="card" style="margin-top:12px">
      <h4 style="margin-bottom:12px">${title}</h4>
      <div class="upload-area" onclick="uploadImage(onDishImageUploaded, 'image/*')">
        <div id="df-preview">${preview || '<span style="font-size:40px">🍜</span><p>点击上传图片</p>'}</div>
        <button type="button" class="btn btn-gray" id="df-upload-btn" style="width:auto;padding:4px 12px;font-size:12px;margin-top:4px">上传图片</button>
      </div>
      <div class="form-label">菜品名称</div><input class="input" id="df-name">
      <div class="form-label">分类</div><select class="input" id="df-category"></select>
      <div class="form-label">描述</div><textarea class="input" id="df-desc" rows="2" style="resize:none;height:60px"></textarea>
      <div class="form-label">价格 / 库存</div>
      <div style="display:flex;gap:8px">
        <input class="input" id="df-price" placeholder="价格" style="flex:1" type="number" step="0.01">
        <input class="input" id="df-stock" placeholder="库存" style="flex:1" type="number">
      </div>
      <div class="form-label">状态</div>
      <select class="input" id="df-status"><option value="1">上架</option><option value="0">下架</option></select>
      <button class="btn btn-primary" style="margin-top:12px" onclick="saveDish()">保存菜品</button>
    </div>`;
}

async function saveDish() {
  const d = {
    name: document.getElementById('df-name').value,
    image: dishImageUrl,
    categoryId: parseInt(document.getElementById('df-category').value) || 0,
    description: document.getElementById('df-desc').value,
    price: parseFloat(document.getElementById('df-price').value) || 0,
    stock: parseInt(document.getElementById('df-stock').value) || 0,
    status: parseInt(document.getElementById('df-status').value)
  };
  if (!d.name) { toast('请填写菜品名称'); return; }
  try {
    if (editingDishId) { await api.put('/merchant/dish/' + editingDishId, d); } else { d.merchantId = adminMerchantSelect; await api.post('/merchant/dish', d); }
    toast('保存成功');
    document.getElementById('dish-form-area').innerHTML = '';
    loadAdminDishList();
  } catch (e) { toast(e.message); }
}

async function deleteDish(id) {
  if (!confirm('确定删除该菜品？')) return;
  try { await api.delete('/merchant/dish/' + id); toast('已删除'); loadAdminDishList(); } catch (e) { toast(e.message); }
}

// ---------- 订单管理 ----------
function statusLabel(s) {
  const map = { PENDING: { text: '待付款', color: '#fa8c16' }, PAID: { text: '已付款', color: '#1890ff' },
    PREPARING: { text: '制作中', color: '#722ed1' }, DELIVERING: { text: '配送中', color: '#13c2c2' },
    COMPLETED: { text: '已完成', color: '#52c41a' }, CANCELLED: { text: '已取消', color: '#999' } };
  const m = map[s] || { text: s, color: '#999' };
  return '<span style="color:' + m.color + ';font-weight:600">' + m.text + '</span>';
}

async function loadAdminOrders(div) {
  div.innerHTML = '<div class="admin-tabs">' +
    '<span class="admin-tab" data-tab="dashboard" onclick="switchAdminTab(\'dashboard\')">数据面板</span>' +
    '<span class="admin-tab" data-tab="merchants" onclick="switchAdminTab(\'merchants\')">商家管理</span>' +
    '<span class="admin-tab" data-tab="dishes" onclick="switchAdminTab(\'dishes\')">菜品管理</span>' +
    '<span class="admin-tab active" data-tab="orders" onclick="switchAdminTab(\'orders\')">订单管理</span>' +
    '</div><div id="admin-order-list" style="margin-top:12px">加载中...</div>';
  try {
    const data = await api.get('/order/all', { page: 0, size: 100 });
    const orders = data.content || data;
    if (!orders || orders.length === 0) {
      document.getElementById('admin-order-list').innerHTML = '<div class="empty">暂无订单</div>';
      return;
    }
    const statuses = ['PENDING', 'PAID', 'PREPARING', 'DELIVERING', 'COMPLETED', 'CANCELLED'];
    var html = '<table style="width:100%;border-collapse:collapse;font-size:13px"><thead><tr style="background:#f5f5f5">' +
      '<th style="padding:8px;text-align:left">订单号</th><th style="padding:8px;text-align:left">用户</th>' +
      '<th style="padding:8px;text-align:right">金额</th><th style="padding:8px;text-align:center">状态</th>' +
      '<th style="padding:8px;text-align:center">时间</th><th style="padding:8px;text-align:center">操作</th>' +
      '</tr></thead><tbody>';
    orders.forEach(function(o) {
      var user = o.user || {};
      var time = o.createTime ? new Date(o.createTime).toLocaleString('zh-CN') : '-';
      html += '<tr style="border-bottom:1px solid #eee">' +
        '<td style="padding:8px">#' + (o.orderNo || o.id) + '</td>' +
        '<td style="padding:8px">' + (user.nickname || '用户' + o.userId) + '</td>' +
        '<td style="padding:8px;text-align:right">&yen;' + ((o.totalAmount || 0).toFixed(2)) + '</td>' +
        '<td style="padding:8px;text-align:center">' + statusLabel(o.status) + '</td>' +
        '<td style="padding:8px;text-align:center;font-size:12px;color:#999">' + time + '</td>' +
        '<td style="padding:8px;text-align:center">' +
          '<select onchange="changeOrderStatus(' + o.id + ',this.value)" style="font-size:12px;padding:2px 4px">' +
            '<option value="">修改状态</option>' +
            statuses.map(function(s) { return '<option value="' + s + '" ' + (o.status === s ? 'selected' : '') + '>' + (mapStatusText(s)) + '</option>'; }).join('') +
          '</select>' +
        '</td></tr>';
    });
    html += '</tbody></table>';
    document.getElementById('admin-order-list').innerHTML = html;
  } catch (e) {
    document.getElementById('admin-order-list').innerHTML = '<div class="empty">加载失败: ' + e.message + '</div>';
  }
}

function mapStatusText(s) {
  const m = { PENDING: '待付款', PAID: '已付款', PREPARING: '制作中', DELIVERING: '配送中', COMPLETED: '已完成', CANCELLED: '已取消' };
  return m[s] || s;
}

async function changeOrderStatus(orderId, newStatus) {
  if (!newStatus) return;
  try {
    await api.put('/order/' + orderId + '/status?status=' + encodeURIComponent(newStatus));
    toast('状态已更新');
    loadAdminOrders(document.getElementById('admin-content'));
  } catch (e) { toast(e.message); }
}

// 商家分类管理
async function loadMerchantCategories() {
  const el = document.getElementById('mf-categories');
  if (!el) return;
  const mid = editingMerchantId;
  if (!mid) { el.innerHTML = '<p style="color:#999;font-size:12px">保存商家后可管理分类</p>'; return; }
  try {
    const cats = await api.get('/merchant/' + mid + '/categories');
    el.innerHTML = cats.map((c, i) => `
      <div style="display:flex;justify-content:space-between;align-items:center;padding:6px 0;border-bottom:1px solid #f0f0f0">
        <span>${c.name} (排序:${c.sortOrder})</span>
        <button class="btn btn-danger" style="width:auto;padding:2px 8px;font-size:11px" onclick="deleteCategory(${c.id})">删除</button>
      </div>
    `).join('') + `
      <div style="display:flex;gap:8px;margin-top:8px">
        <input class="input" id="new-cat-name" placeholder="新分类名" style="flex:1">
        <input class="input" id="new-cat-sort" placeholder="排序" style="width:60px" type="number" value="0">
        <button class="btn btn-primary" style="width:auto;padding:8px 12px;font-size:12px" onclick="addCategory()">添加</button>
      </div>`;
  } catch {}
}

async function addCategory() {
  const name = document.getElementById('new-cat-name').value;
  const sort = document.getElementById('new-cat-sort').value;
  if (!name) { toast('请输入分类名'); return; }
  try {
    await api.post('/merchant/category', { merchantId: editingMerchantId, name, sortOrder: parseInt(sort) || 0 });
    toast('已添加');
    loadMerchantCategories();
  } catch (e) { toast(e.message); }
}

async function deleteCategory(id) {
  if (!confirm('确定删除？')) return;
  try { await api.delete('/merchant/category/' + id); toast('已删除'); loadMerchantCategories(); } catch (e) { toast(e.message); }
}

// ==================== 初始化 ====================
const pageDataLoaders = {
  'address': loadAddresses,
  'rider': loadRider,
  'admin': loadAdmin,
};

const origShowPage = showPage;
showPage = function(page, push) {
  origShowPage(page, push);
  if (pageDataLoaders[page]) {
    try { pageDataLoaders[page](); } catch {}
  }
};

// 启动
if (localStorage.getItem('token')) {
  showPage('index', false);
}
