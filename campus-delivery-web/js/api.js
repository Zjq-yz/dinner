// API 请求模块
const BASE_URL = 'http://localhost:8080';
const API_URL = BASE_URL + '/api';

const api = {
  async request(url, method = 'GET', data = null) {
    const token = localStorage.getItem('token');
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers['Authorization'] = token;

    const config = { method, headers };
    if (data && method !== 'GET') config.body = JSON.stringify(data);

    const res = await fetch(API_URL + url, config);
    if (res.status === 401) {
      localStorage.removeItem('token');
      window.location.reload();
      throw new Error('未登录');
    }
    const json = await res.json();
    if (json.code !== 200) throw new Error(json.message || '请求失败');
    return json.data;
  },

  // 文件上传
  async upload(url, formData) {
    const token = localStorage.getItem('token');
    const headers = {};
    if (token) headers['Authorization'] = token;

    const res = await fetch(API_URL + url, {
      method: 'POST',
      headers,
      body: formData
    });
    if (res.status === 401) {
      localStorage.removeItem('token');
      window.location.reload();
      throw new Error('未登录');
    }
    const json = await res.json();
    if (json.code !== 200) throw new Error(json.message || '上传失败');
    return json.data;
  },

  get: (url, params = {}) => {
    const qs = Object.keys(params).length ? '?' + new URLSearchParams(params).toString() : '';
    return api.request(url + qs, 'GET');
  },
  post: (url, data) => api.request(url, 'POST', data),
  put: (url, data) => api.request(url, 'PUT', data),
  delete: (url) => api.request(url, 'DELETE')
};
