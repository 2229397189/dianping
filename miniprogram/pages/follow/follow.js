/**
 * 关注列表页面（好友关注模块）
 * 功能：
 * 1. 关注列表展示（Redis Set）
 * 2. 粉丝列表展示
 * 3. 共同关注查看（SINTER交集）
 * 4. 关注/取消关注操作
 * 5. 点击用户进入其主页
 */
const { get, put } = require('../../utils/request')

Page({
  data: {
    userId: null,
    type: 'follows',   // follows | fans | common
    list: [],
    loading: true,
    noMore: false,
    currentUserId: null  // 当前查看的用户ID（用于共同关注）
  },

  onLoad(options) {
    let type = options.type || 'follows'
    let userId = options.userId

    if (!userId) {
      // 如果没有传userId，使用当前登录用户
      const userInfo = wx.getStorageSync('userInfo')
      if (userInfo) {
        userId = userInfo.id
      } else {
        wx.showToast({ title: '请先登录', icon: 'none' })
        setTimeout(() => wx.navigateBack(), 1500)
        return
      }
    }

    this.setData({ userId, type, currentUserId: userId })

    // 设置标题
    const titles = { follows: '我的关注', fans: '我的粉丝', common: '共同关注' }
    wx.setNavigationBarTitle({ title: titles[type] || '关注列表' })

    this.loadData()
  },

  /** 加载数据 */
  async loadData() {
    this.setData({ loading: true })
    try {
      const { userId, type } = this.data
      let res

      switch (type) {
        case 'follows':
          res = await get(`/follow/list/${userId}`, {}, { showLoading: false })
          break
        case 'fans':
          res = await get(`/follow/fans/${userId}`, {}, { showLoading: false })
          break
        case 'common':
          // 共同关注：当前用户和目标用户的关注取交集
          res = await get(`/follow/or/common/${userId}`, {}, { showLoading: false })
          break
        default:
          res = await get(`/follow/list/${userId}`)
      }

      let list = []
      if (res.data) {
        // Set返回的是字符串ID数组，需要查询用户详情
        if (Array.isArray(res.data)) {
          list = res.data.map(id => ({
            id: id,
            nickName: `用户${id}`,
            icon: '/static/images/default-avatar.png',
            isFollowed: type === 'fans' ? false : true
          }))
        }
      }

      this.setData({ list, noMore: true })
    } catch (e) {
      console.error('加载数据失败', e)
    } finally {
      this.setData({ loading: false })
    }
  },

  /** 关注/取消关注 */
  async onToggleFollow(e) {
    const targetUserId = e.currentTarget.dataset.id
    const item = this.data.list.find(u => u.id == targetUserId)
    if (!item) return

    try {
      await put(`/follow/${targetUserId}/${!item.isFollowed}`)

      // 更新本地状态
      const list = this.data.list.map(u => {
        if (u.id == targetUserId) {
          u.isFollowed = !u.isFollowed
        }
        return u
      })
      this.setData({ list })

      wx.showToast({
        title: item.isFollowed ? '已关注' : '已取消关注',
        icon: 'none'
      })
    } catch (e) { console.error('关注操作失败', e) }
  },

  /** 查看共同关注 */
  onViewCommon(e) {
    const targetUserId = e.currentTarget.dataset.id
    wx.navigateTo({
      url: `/pages/follow/follow?userId=${targetUserId}&type=common`
    })
  },

  /** 点击用户 → 查看TA的主页/博客 */
  onUserTap(e) {
    const userId = e.currentTarget.dataset.id
    // 跳转到该用户的博客列表（复用blog页面，可扩展为个人主页）
    wx.navigateTo({ url: `/pages/blog-detail/blog-detail?authorId=${userId}` })
  },

  /** 下拉刷新 */
  onPullDownRefresh() {
    this.loadData()
    wx.stopPullDownRefresh()
  },

  /** 分享 */
  onShareAppMessage() {
    return { title: '黑马点评 - 发现有趣的人', path: '/pages/index/index' }
  }
})
