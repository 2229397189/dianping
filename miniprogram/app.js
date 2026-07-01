/**
 * 黑马点评 - 微信小程序入口
 * 功能模块：
 * 1. 首页 - 附近商铺（GEO定位）
 * 2. 商铺详情 - 点评/优惠券
 * 3. 登录 - 短信验证码登录
 * 4. 探店博客 - 达人探店/点赞排行
 * 5. 秒杀 - 优惠券秒杀
 * 6. 我的 - 签到/关注/个人信息
 * 7. 关注列表 - 共同关注
 */
App({
  globalData: {
    // 后端API地址
    baseUrl: 'http://localhost:8081',
    // 用户Token
    token: wx.getStorageSync('token') || '',
    // 用户信息
    userInfo: wx.getStorageSync('userInfo') || null,
    // 当前位置
    location: { x: 0, y: 0 }
  },

  onLaunch() {
    console.log('黑马点评小程序启动')
    this.checkLoginStatus()
    this.getLocation()
  },

  /**
   * 检查登录状态
   */
  checkLoginStatus() {
    const token = wx.getStorageSync('token')
    if (token) {
      this.globalData.token = token
      this.globalData.userInfo = wx.getStorageSync('userInfo')
    }
  },

  /**
   * 获取当前位置（用于附近商户GEO查询）
   */
  getLocation() {
    wx.getLocation({
      type: 'gcj02',
      success: (res) => {
        this.globalData.location.x = res.longitude
        this.globalData.location.y = res.latitude
        console.log('当前位置:', this.globalData.location)
      },
      fail: () => {
        console.warn('获取位置失败，使用默认坐标')
        this.globalData.location.x = 116.397
        this.globalData.location.y = 39.916
      }
    })
  }
})
