/**
 * 统一请求封装
 * 特性：
 * 1. 自动携带Token到请求头
 * 2. Token过期自动跳转登录
 * 3. 统一错误处理和Toast提示
 * 4. 请求/响应拦截器
 */

const app = getApp()

const BASE_URL = 'http://localhost:8081'

/**
 * 发起HTTP请求
 * @param {Object} options 请求配置
 * @param {string} options.url 请求路径（不含baseUrl）
 * @param {string} [options.method='GET'] 请求方法
 * @param {Object} [options.data] 请求数据
 * @param {boolean} [options.showLoading=true] 是否显示加载中
 * @param {boolean} [options.showError=true] 是否显示错误Toast
 */
function request(options) {
  const { url, method = 'GET', data = {}, showLoading = true, showError = true } = options

  if (showLoading) {
    wx.showLoading({ title: '加载中...', mask: true })
  }

  return new Promise((resolve, reject) => {
    wx.request({
      url: BASE_URL + url,
      method,
      data,
      header: {
        'Content-Type': 'application/json',
        'authorization': app.globalData.token || ''
      },
      success(res) {
        if (showLoading) wx.hideLoading()

        // Token过期或未登录
        if (res.statusCode === 401) {
          wx.removeStorageSync('token')
          wx.removeStorageSync('userInfo')
          app.globalData.token = ''
          app.globalData.userInfo = null

          wx.showToast({ title: '请先登录', icon: 'none' })
          setTimeout(() => {
            wx.navigateTo({ url: '/pages/login/login' })
          }, 1500)
          reject(new Error('未登录'))
          return
        }

        // 业务成功
        if (res.data && res.data.success !== false) {
          resolve(res.data)
          return
        }

        // 业务失败
        if (showError && res.data && res.data.errorMsg) {
          wx.showToast({ title: res.data.errorMsg, icon: 'none' })
        }
        reject(res.data)
      },
      fail(err) {
        if (showLoading) wx.hideLoading()
        if (showError) {
          wx.showToast({ title: '网络异常，请检查网络', icon: 'none' })
        }
        reject(err)
      }
    })
  })
}

// ==================== 快捷方法 ====================

/** GET请求 */
function get(url, data, options = {}) {
  return request({ url, method: 'GET', data, ...options })
}

/** POST请求 */
function post(url, data, options = {}) {
  return request({ url, method: 'POST', data, ...options })
}

/** PUT请求 */
function put(url, data, options = {}) {
  return request({ url, method: 'PUT', data, ...options })
}

/** DELETE请求 */
function del(url, data, options = {}) {
  return request({ url, method: 'DELETE', data, ...options })
}

module.exports = { request, get, post, put, del, BASE_URL }
