/**
 * 博客详情页（达人探店模块）
 * 功能：
 * 1. 博客完整内容展示（图文）
 * 2. 点赞/取消点赞（SortedSet一人一赞）
 * 3. Top5点赞排行榜展示
 * 4. 关注作者功能
 * 5. 评论列表（预留）
 */
const { get, put } = require('../../utils/request')

Page({
  data: {
    blogId: null,
    blog: null,
    imagesList: [],
    // 点赞排行Top5
    likeTop5: [],
    // 当前用户是否已点赞
    isLiked: false,
    // 是否已关注作者
    isFollowed: false,
    loading: true
  },

  onLoad(options) {
    if (options.id) {
      this.setData({ blogId: options.id })
      this.loadBlogDetail()
      this.loadLikeTop5()
    }
  },

  /** 加载博客详情 */
  async loadBlogDetail() {
    try {
      const res = await get(`/blog/${this.data.blogId}`)
      if (res.data) {
        const blog = res.data
        blog.imagesList = blog.images ? JSON.parse(blog.images) : []
        this.setData({
          blog,
          imagesList: blog.imagesList,
          isLiked: blog.isLiked || false
        })
        wx.setNavigationBarTitle({ title: blog.title || '探店详情' })
        // 检查是否关注了作者
        this.checkFollowStatus(blog.userId)
      }
    } catch (e) {
      console.error('加载博客详情失败', e)
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  /** 加载Top5点赞排行榜（ZREVRANGE） */
  async loadLikeTop5() {
    try {
      const res = await get(`/blog/likes/${this.data.blogId}`, {}, { showLoading: false })
      if (res.data) {
        this.setData({ likeTop5: res.data })
      }
    } catch (e) { console.error('加载点赞排行失败', e) }
  },

  /** 检查是否关注作者 */
  async checkFollowStatus(authorId) {
    try {
      const res = await get(`/follow/or/common/${authorId}`, {}, { showLoading: false })
      // 简化处理：如果共同关注结果非空则认为有关注关系
      // 实际应调用独立的isFollow接口
    } catch (e) { /* 静默 */ }
  },

  /** 点赞/取消点赞（ZADD/ZREM） */
  async onToggleLike() {
    try {
      await put(`/blog/like/${this.data.blogId}`)
      const { blog } = this.data
      blog.isLiked = !blog.isLiked
      blog.liked += blog.isLiked ? 1 : -1
      this.setData({
        blog,
        isLiked: blog.isLiked
      })
      // 刷新排行榜
      this.loadLikeTop5()
      wx.showToast({
        title: blog.isLiked ? '点赞成功' : '已取消点赞',
        icon: 'none'
      })
    } catch (e) { console.error('点赞操作失败', e) }
  },

  /** 关注/取消关注作者 */
  async onToggleFollow() {
    const authorId = this.data.blog ? this.data.blog.userId : null
    if (!authorId) return

    try {
      await put(`/follow/${authorId}/${!this.data.isFollowed}`)
      this.setData({ isFollowed: !this.data.isFollowed })
      wx.showToast({
        title: this.data.isFollowed ? '关注成功' : '已取消关注',
        icon: 'none'
      })
    } catch (e) { console.error('关注操作失败', e) }
  },

  /** 点击商铺 → 进入商铺详情 */
  onShopTap() {
    const shopId = this.data.blog ? this.data.blog.shopId : null
    if (shopId) {
      wx.navigateTo({ url: `/pages/shop-detail/shop-detail?id=${shopId}` })
    }
  },

  /** 点击用户 → 进入用户主页 */
  onUserTap() {
    const userId = this.data.blog ? this.data.blog.userId : null
    if (userId) {
      wx.navigateTo({ url: `/pages/follow/follow?userId=${userId}` })
    }
  },

  /** 预览图片 */
  onPreviewImage(e) {
    const url = e.currentTarget.dataset.url
    const urls = this.data.imagesList
    wx.previewImage({ current: url, urls })
  },

  /** 分享 */
  onShareAppMessage() {
    const { blog } = this.data
    return {
      title: blog ? blog.title : '探店分享 - 黑马点评',
      path: `/pages/blog-detail/blog-detail?id=${this.data.blogId}`
    }
  }
})
