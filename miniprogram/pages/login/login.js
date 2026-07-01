/**
 * 登录页 - 短信验证码登录
 * 功能：
 * 1. 手机号输入 + 格式校验
 * 2. 发送验证码（60秒倒计时防重复发送）
 * 3. 验证码登录
 * 4. Token存储到本地和全局数据
 * 5. 登录成功自动返回上一页
 */
const { post } = require('../../utils/request')

Page({
  data: {
    phone: '',
    code: '',
    countdown: 0,
    sending: false,
    loggingIn: false,
    agreed: true
  },

  timer: null,

  onUnload() {
    if (this.timer) clearInterval(this.timer)
  },

  /** 输入手机号 */
  onPhoneInput(e) {
    this.setData({ phone: e.detail.value.trim() })
  },

  /** 输入验证码 */
  onCodeInput(e) {
    this.setData({ code: e.detail.value.trim() })
  },

  /** 发送验证码 */
  async sendCode() {
    const { phone, countdown, sending } = this.data
    if (sending || countdown > 0) return

    // 校验手机号格式
    if (!phone || !/^1[3-9]\d{9}$/.test(phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' })
      return
    }

    this.setData({ sending: true })

    try {
      await post('/user/code', { phone })
      wx.showToast({ title: '验证码已发送', icon: 'success' })

      // 开始60秒倒计时
      this.setData({ countdown: 60 })
      this.timer = setInterval(() => {
        const cd = this.data.countdown - 1
        this.setData({ countdown: cd })
        if (cd <= 0) {
          clearInterval(this.timer)
          this.timer = null
          this.setData({ sending: false })
        }
      }, 1000)
    } catch (e) {
      console.error('发送验证码失败', e)
    } finally {
      this.setData({ sending: false })
    }
  },

  /** 登录 */
  async doLogin() {
    const { phone, code, loggingIn, agreed } = this.data
    if (loggingIn) return

    if (!phone || !/^1[3-9]\d{9}$/.test(phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' })
      return
    }
    if (!code || code.length !== 6) {
      wx.showToast({ title: '请输入6位验证码', icon: 'none' })
      return
    }
    if (!agreed) {
      wx.showToast({ title: '请先同意用户协议', icon: 'none' })
      return
    }

    this.setData({ loggingIn: true })

    try {
      const res = await post('/user/login', { phone, code })

      // 存储Token和用户信息
      const token = res.data
      wx.setStorageSync('token', token)

      // 获取用户信息并存储
      const userRes = await require('../../utils/request').get('/user/me')
      if (userRes.data) {
        wx.setStorageSync('userInfo', userRes.data)
        const app = getApp()
        app.globalData.token = token
        app.globalData.userInfo = userRes.data
      }

      wx.showToast({ title: '登录成功', icon: 'success' })

      setTimeout(() => {
        wx.navigateBack({ fail: () => wx.switchTab({ url: '/pages/index/index' }) })
      }, 1500)
    } catch (e) {
      console.error('登录失败', e)
    } finally {
      this.setData({ loggingIn: false })
    }
  },

  /** 同意协议切换 */
  onAgreeChange() {
    this.setData({ agreed: !this.data.agreed })
  },

  /** 查看用户协议 */
  onProtocol() {
    wx.showModal({
      title: '用户协议',
      content: '欢迎使用黑马点评！本应用仅用于学习交流，请勿用于商业用途。您的个人信息将被严格保护。',
      showCancel: false,
      confirmText: '我知道了'
    })
  }
})
