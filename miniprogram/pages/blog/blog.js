/**
 * 探店博客列表页（达人探店模块）
 * 功能：
 * 1. 热门博客列表（按点赞数排序）
 * 2. 下拉刷新 + 上拉加载更多
 * 3. 点击进入博客详情
 * 4. 发布新博客入口
 */
const { get, post } = require('../../utils/request')
const { setCache, getCache } = require('../../utils/cache')

Page({
  data: {
    blogList: [],
    current: 1,
    loading: false,
    noMore: false
  },

  onLoad() {
    this.loadBlogs(true)
  },

  onShow() {
    // 每次显示时刷新列表（可能有新的点赞）
  },

  /** 加载热门博客列表 */
  async loadBlogs(isRefresh = false) {
    if (this.data.loading || this.data.noMore) return
    this.setData({ loading: true })

    if (isRefresh) {
      this.setData({ current: 1, noMore: false })
    }

    try {
      const res = await get('/blog/hot', {
        current: isRefresh ? 1 : this.data.current
      })

      let list = []
      if (res.data && res.data.records) {
        list = res.data.records.map(blog => ({
          ...blog,
          imagesList: blog.images ? JSON.parse(blog.images) : [],
          likedIcon: blog.isLiked ? '❤️' : '🤍'
        }))
      }

      if (isRefresh) {
        this.setData({ blogList: list, current: 1 })
      } else {
        this.setData({
          blogList: [...this.data.blogList, ...list],
          current: this.data.current + 1
        })
      }

      if (!res.data || list.length < 10) {
        this.setData({ noMore: true })
      }

      setCache('blog_list', this.data.blogList)
    } catch (e) {
      console.error('加载博客失败', e)
      const cached = getCache('blog_list')
      if (cached && this.data.blogList.length === 0) {
        this.setData({ blogList: cached })
      }
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  /** 点击博客卡片 → 详情 */
  onBlogTap(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/blog-detail/blog-detail?id=${id}` })
  },

  /** 发布新博客 */
  onPublish() {
    // 检查登录状态
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      setTimeout(() => {
        wx.navigateTo({ url: '/pages/login/login' })
      }, 1500)
      return
    }
    wx.showModal({
      title: '发布探店笔记',
      content: '是否前往发布页面？',
      success(res) {
        if (res.confirm) {
          wx.showToast({ title: '发布功能开发中', icon: 'none' })
        }
      }
    })
  },

  /** 点赞快捷操作 */
  async onQuickLike(e) {
    const id = e.currentTarget.dataset.id
    e.stopPropagation()
    try {
      await put(`/blog/like/${id}`)
      // 更新本地状态
      const list = this.data.blogList.map(b => {
        if (b.id === id) {
          b.isLiked = !b.isLiked
          b.liked += b.isLiked ? 1 : -1
          b.likedIcon = b.isLiked ? '❤️' : '🤍'
        }
        return b
      })
      this.setData({ blogList: list })
    } catch (err) { /* 静默 */ }
  },

  onPullDownRefresh() { this.loadBlogs(true) },
  onReachBottom() { this.loadBlogs(false) },

  onShareAppMessage() {
    return { title: '黑马点评 - 发现好店', path: '/pages/blog/blog' }
  }
})
