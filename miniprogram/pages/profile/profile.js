/**
 * 我的页面（个人中心）
 * 功能：
 * 1. 用户信息展示（头像/昵称）
 * 2. 每日签到（BitMap位图标记）
 * 3. 签到日历展示（本月签到状态）
 * 4. 连续签到天数统计
 * 5. 我的关注 / 我的粉丝入口
 * 6. 我的订单 / 我的博客
 * 7. 退出登录
 */
const { get, post } = require('../../utils/request')
const app = getApp()

Page({
  data: {
    userInfo: null,
    isLoggedIn: false,
    // 签到相关
    signStatusList: [],      // 本月签到状态数组 [true/false...]
    signCount: 0,            // 连续签到天数
    todaySigned: false,       // 今天是否已签到
    signing: false,
    // UV统计
    uvCount: 0,
    // 功能菜单
    menuList: [
      { icon: '📝', title: '我的博客', url: '/pages/blog-detail/blog-detail?mode=mine' },
      { icon: '🎫', title: '我的订单', url: '' },
      { icon: '❤️', title: '我的点赞', url: '' },
      { icon: '⭐', title: '我的收藏', url: '' }
    ]
  },

  onShow() {
    this.checkLogin()
  },

  /** 检查登录状态并加载用户信息 */
  checkLogin() {
    const token = app.globalData.token || wx.getStorageSync('token')
    const userInfo = app.globalData.userInfo || wx.getStorageSync('userInfo')

    if (token && userInfo) {
      this.setData({
        isLoggedIn: true,
        userInfo: userInfo
      })
      // 加载签到数据
      this.loadSignStatus()
      this.loadSignCount()
    } else {
      this.setData({ isLoggedIn: false, userInfo: null })
    }
  },

  /** 加载本月签到状态（BitMap位图） */
  async loadSignStatus() {
    try {
      const res = await get('/sign/status', {}, { showLoading: false })
      if (res.data && Array.isArray(res.data)) {
        const statusList = res.data
        const today = new Date().getDate()
        const todaySigned = statusList[today - 1] === true || statusList[today - 1] === 1

        this.setData({
          signStatusList: statusList,
          todaySigned: todaySigned
        })
      }
    } catch (e) { console.error('加载签到状态失败', e) }
  },

  /** 加载连续签到天数 */
  async loadSignCount() {
    try {
      const res = await get('/sign/count', {}, { showLoading: false })
      if (res.data !== undefined && res.data !== null) {
        this.setData({ signCount: res.data })
      }
    } catch (e) { console.error('加载签到天数失败', e) }
  },

  /** 执行签到操作（SETBIT） */
  async doSign() {
    if (!this.data.isLoggedIn) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      setTimeout(() => wx.navigateTo({ url: '/pages/login/login' }), 1500)
      return
    }

    if (this.data.todaySigned) {
      wx.showToast({ title: '今天已经签过了~', icon: 'none' })
      return
    }

    if (this.data.signing) return
    this.setData({ signing: true })

    try {
      const res = await post('/sign')
      if (res.success !== false) {
        wx.showToast({ title: '✅ 签到成功！', icon: 'success' })
        // 刷新签到状态
        this.loadSignStatus()
        this.loadSignCount()
      }
    } catch (e) { /* 错误已在request中处理 */ }
    finally { this.setData({ signing: false }) }
  },

  /** 跳转关注列表 */
  onGoFollows() {
    if (!this.data.isLoggedIn) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      return
    }
    const userId = this.data.userInfo ? this.data.userInfo.id : null
    if (userId) {
      wx.navigateTo({ url: `/pages/follow/follow?userId=${userId}&type=follows` })
    }
  },

  /** 跳转粉丝列表 */
  onGoFans() {
    if (!this.data.isLoggedIn) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      return
    }
    const userId = this.data.userInfo ? this.data.userInfo.id : null
    if (userId) {
      wx.navigateTo({ url: `/pages/follow/follow?userId=${userId}&type=fans` })
    }
  },

  /** 跳转登录页 */
  onGoLogin() {
    wx.navigateTo({ url: '/pages/login/login' })
  },

  /** 菜单项点击 */
  onMenuTap(e) {
    const url = e.currentTarget.dataset.url
    if (!url) {
      wx.showToast({ title: '功能开发中~', icon: 'none' })
      return
    }
    wx.navigateTo({ url })
  },

  /** 退出登录 */
  onLogout() {
    wx.showModal({
      title: '提示',
      content: '确定要退出登录吗？',
      success(res) {
        if (res.confirm) {
          // 清除本地存储
          wx.removeStorageSync('token')
          wx.removeStorageSync('userInfo')
          app.globalData.token = ''
          app.globalData.userInfo = null

          wx.showToast({ title: '已退出登录', icon: 'success' })
          setTimeout(() => {
            // 刷新当前页面
            const pages = getCurrentPages()
            const currentPage = pages[pages.length - 1]
            currentPage.onShow()
          }, 1000)
        }
      }
    })
  },

  /** 分享 */
  onShareAppMessage() {
    return { title: '黑马点评 - 发现身边好店', path: '/pages/index/index' }
  }
})
