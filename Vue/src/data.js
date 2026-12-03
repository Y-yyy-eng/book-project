// 后端尚未提供的演示数据与常量
// 图书、分类已改为调用 book-service，不再使用本地种子数据

// 订单状态
export const FSM_STATES = [
  { key: 'pending', lbl: '待支付' },
  { key: 'paid', lbl: '已支付' },
  { key: 'shipped', lbl: '已发货' },
  { key: 'done', lbl: '已完成' },
]

export const STATUS_META = {
  pending: { label: '待支付', cls: 'status-pending' },
  paid: { label: '已支付', cls: 'status-paid' },
  shipped: { label: '已发货', cls: 'status-shipped' },
  done: { label: '已完成', cls: 'status-done' },
  cancel: { label: '已取消', cls: 'status-cancel' },
}

// 初始订单数据（createdAt 用于待支付倒计时）
export const ORDERS = [
  { no: 'TS20261008001', status: 'pending', items: [
    { id: 1, title: '百年孤独', qty: 1 },
    { id: 8, title: '深入理解计算机系统', qty: 1 },
  ], total: 194, time: '今天 14:32', createdAt: Date.now() - 5 * 60 * 1000, address: '北京市朝阳区XX路XX号' },
  { no: 'TS20261005008', status: 'shipped', items: [
    { id: 2, title: '活着', qty: 2 },
  ], total: 56, time: '10-05 09:14', address: '上海市浦东新区XX大道88号' },
  { no: 'TS20260928003', status: 'done', items: [
    { id: 5, title: '人类简史', qty: 1 },
    { id: 15, title: '思考，快与慢', qty: 1 },
  ], total: 137, time: '09-28 20:05', address: '广州市天河区XX路12号' },
  { no: 'TS20260915006', status: 'cancel', items: [
    { id: 12, title: '小王子', qty: 3 },
  ], total: 75, time: '09-15 11:20', address: '深圳市南山区XX科技园' },
]

// 轮播图数据
export const BANNERS = [
  { id: 1, title: '秋季读书节', subtitle: '全场图书满199减50', tag: '限时特惠', bg: 'linear-gradient(135deg, #2d1b69, #5b3a9e)', icon: '📚' },
  { id: 2, title: '编程经典必读', subtitle: '计算机图书专场 低至5折', tag: '技术专享', bg: 'linear-gradient(135deg, #1a3a4a, #2c6e8a)', icon: '💻' },
  { id: 3, title: '新书速递', subtitle: '每周上新 抢先试读', tag: '新品首发', bg: 'linear-gradient(135deg, #4a1a2a, #8a3a4a)', icon: '🆕' },
]

// 优惠券中心
export const COUPONS = [
  { id: 'c1', name: '新人立减券', off: 10, min: 50, tag: '新人专享', desc: '全场通用 · 满50元可用' },
  { id: 'c2', name: '满减优惠券', off: 30, min: 150, tag: '限时领取', desc: '全场通用 · 满150元可用' },
  { id: 'c3', name: '大额回馈券', off: 50, min: 199, tag: '会员福利', desc: '全场通用 · 满199元可用' },
]

// 初始评论数据
export const SEED_REVIEWS = [
  { bookId: 1, user: '南风知我意', rating: 5, text: '魔幻现实主义的巅峰之作，读完仿佛走完了一整个人生。装帧精美，值得收藏。', time: '2026-09-21' },
  { bookId: 1, user: '拾光阅读者', rating: 4, text: '人物关系有点复杂，建议边读边画族谱图，读完会很有成就感。', time: '2026-08-30' },
  { bookId: 2, user: '半山小记', rating: 5, text: '余华的文字朴素却有千钧之力，一口气读完，久久不能平静。', time: '2026-09-02' },
  { bookId: 5, user: '阿澜要上进', rating: 5, text: '认知革命那部分太精彩了，刷新了我对人类历史的理解，强烈推荐。', time: '2026-07-18' },
  { bookId: 8, user: '码农进阶中', rating: 5, text: 'CSAPP 名不虚传，配合实验做收获更大。印刷清晰，是正版好书。', time: '2026-09-15' },
  { bookId: 12, user: '童心未泯', rating: 5, text: '送给侄子的礼物，自己也重读了一遍，每个年龄段读都有不同感受。', time: '2026-06-11' },
]

// ===== 首页 / 无后端演示数据 =====
// 后端服务未启动时，前端仍能以完整内容展示与浏览。
export const DEMO_CATEGORIES = [
  { id: 1, name: '文学小说', sortOrder: 1, status: 1 },
  { id: 2, name: '人文社科', sortOrder: 2, status: 1 },
  { id: 3, name: '科技编程', sortOrder: 3, status: 1 },
  { id: 4, name: '少儿教育', sortOrder: 4, status: 1 },
  { id: 5, name: '经济管理', sortOrder: 5, status: 1 },
  { id: 6, name: '生活艺术', sortOrder: 6, status: 1 },
]

export const DEMO_BOOKS = [
  {
    id: 1, title: '百年孤独', author: '加西亚·马尔克斯', isbn: '9787544253994',
    categoryId: 1, categoryName: '文学小说', price: 59, stock: 36, cover: '',
    publisher: '南海出版公司', pages: 360, rating: 4.9, sales: 2860, hot: true,
    description: '魔幻现实主义的巅峰之作。布恩迪亚家族七代人的传奇故事，在马孔多小镇的兴衰中，写尽孤独、爱与遗忘。',
  },
  {
    id: 2, title: '活着', author: '余华', isbn: '9787506365437',
    categoryId: 1, categoryName: '文学小说', price: 28, stock: 52, cover: '',
    publisher: '作家出版社', pages: 191, rating: 4.9, sales: 4120, hot: true,
    description: '讲述一个人和他命运之间的友情，讲述人如何承受巨大的苦难，也讲述眼泪的宽广与丰富。',
  },
  {
    id: 3, title: '人类简史', author: '尤瓦尔·赫拉利', isbn: '9787508647357',
    categoryId: 2, categoryName: '人文社科', price: 68, stock: 28, cover: '',
    publisher: '中信出版社', pages: 440, rating: 4.8, sales: 1980, hot: true,
    description: '从认知革命、农业革命到科学革命，重新审视智人如何成为世界的主人，以及我们为此付出的代价。',
  },
  {
    id: 4, title: '深入理解计算机系统', author: 'Randal E. Bryant', isbn: '9787111544937',
    categoryId: 3, categoryName: '科技编程', price: 139, stock: 12, cover: '',
    publisher: '机械工业出版社', pages: 737, rating: 4.9, sales: 860, hot: true,
    description: '从程序员视角理解计算机系统，贯穿数据表示、汇编、处理器、存储层次与链接，是计算机科学的经典教材。',
  },
  {
    id: 5, title: '小王子', author: '圣埃克苏佩里', isbn: '9787020042494',
    categoryId: 4, categoryName: '少儿教育', price: 25, stock: 64, cover: '',
    publisher: '人民文学出版社', pages: 128, rating: 4.9, sales: 3560, hot: true,
    description: '写给大人的童话。小王子离开自己的星球，在旅途中遇见各种各样的大人，也遇见狐狸与爱。',
  },
  {
    id: 6, title: '思考，快与慢', author: '丹尼尔·卡尼曼', isbn: '9787508633558',
    categoryId: 5, categoryName: '经济管理', price: 69, stock: 24, cover: '',
    publisher: '中信出版社', pages: 418, rating: 4.7, sales: 1540, hot: false,
    description: '诺贝尔经济学奖得主卡尼曼的代表作。系统 1 与系统 2 如何塑造判断、决策与偏见。',
  },
  {
    id: 7, title: '置身事内', author: '兰小欢', isbn: '9787208171381',
    categoryId: 5, categoryName: '经济管理', price: 65, stock: 31, cover: '',
    publisher: '上海人民出版社', pages: 340, rating: 4.8, sales: 1320, hot: true,
    description: '从地方政府投融资到产业政策，理解中国经济运行的真实逻辑，以及发展与治理之间的张力。',
  },
  {
    id: 8, title: '艺术的故事', author: '贡布里希', isbn: '9787549550715',
    categoryId: 6, categoryName: '生活艺术', price: 168, stock: 9, cover: '',
    publisher: '广西美术出版社', pages: 688, rating: 4.9, sales: 720, hot: true,
    description: '从史前洞窟到现代实验，一部写给所有人的艺术史。清晰、优雅，且始终充满对观看的热爱。',
  },
  {
    id: 9, title: '月亮与六便士', author: '毛姆', isbn: '9787505733336',
    categoryId: 1, categoryName: '文学小说', price: 39, stock: 44, cover: '',
    publisher: '中国友谊出版公司', pages: 304, rating: 4.7, sales: 2210, hot: false,
    description: '满地都是六便士，他却抬头看见了月亮。一个关于理想、代价与自由的故事。',
  },
  {
    id: 10, title: '人类群星闪耀时', author: '斯蒂芬·茨威格', isbn: '9787544766067',
    categoryId: 2, categoryName: '人文社科', price: 45, stock: 38, cover: '',
    publisher: '译林出版社', pages: 288, rating: 4.8, sales: 1680, hot: false,
    description: '十四个改变人类历史的瞬间，茨威格以诗人的笔触写下决定性的时刻。',
  },
  {
    id: 11, title: '代码整洁之道', author: 'Robert C. Martin', isbn: '9787115216878',
    categoryId: 3, categoryName: '科技编程', price: 59, stock: 21, cover: '',
    publisher: '人民邮电出版社', pages: 388, rating: 4.8, sales: 940, hot: false,
    description: 'Clean Code 中文版。命名、函数、注释、测试与重构，一套让代码保持可读与可维护的实践。',
  },
  {
    id: 12, title: '窗边的小豆豆', author: '黑柳彻子', isbn: '9787544288590',
    categoryId: 4, categoryName: '少儿教育', price: 32, stock: 48, cover: '',
    publisher: '南海出版公司', pages: 232, rating: 4.8, sales: 2460, hot: false,
    description: '巴学园里，一个被退学的小女孩遇见了懂得倾听的小林校长。关于教育、尊重与童年的温柔之书。',
  },
  {
    id: 13, title: '设计中的设计', author: '原研哉', isbn: '9787544246507',
    categoryId: 6, categoryName: '生活艺术', price: 58, stock: 19, cover: '',
    publisher: '山东人民出版社', pages: 288, rating: 4.8, sales: 610, hot: true,
    description: '设计不是制造新奇，而是重新发现日常。原研哉关于留白、感知与生活本质的思考。',
  },
  {
    id: 14, title: '枪炮、病菌与钢铁', author: '贾雷德·戴蒙德', isbn: '9787532774219',
    categoryId: 2, categoryName: '人文社科', price: 78, stock: 17, cover: '',
    publisher: '上海译文出版社', pages: 516, rating: 4.7, sales: 890, hot: false,
    description: '为什么是欧亚大陆的人征服了世界？从地理、生物与社会演化，解释文明差异的深层根源。',
  },
  {
    id: 15, title: '被讨厌的勇气', author: '岸见一郎', isbn: '9787111495482',
    categoryId: 5, categoryName: '经济管理', price: 39, stock: 42, cover: '',
    publisher: '机械工业出版社', pages: 232, rating: 4.6, sales: 1780, hot: true,
    description: '以对话形式讲透阿德勒心理学：课题分离、共同体感觉，以及获得自由的勇气。',
  },
  {
    id: 16, title: '给孩子的诗', author: '北岛 编', isbn: '9787508643588',
    categoryId: 4, categoryName: '少儿教育', price: 45, stock: 26, cover: '',
    publisher: '中信出版社', pages: 248, rating: 4.8, sales: 540, hot: false,
    description: '北岛为孩子挑选的 101 首诗，从古典到现代，让语言的美在童年生根。',
  },
]

export const HOME_JOURNAL = [
  {
    id: 1, date: '2026.10.18', tag: '书店手记', title: '一间书店，如何成为一座城市的下雨天',
    image: '/images/bookshop-1600.webp', size: 'wide',
  },
  {
    id: 2, date: '2026.09.30', tag: '旧书新知', title: '旧书的气味，是时间留下的批注',
    image: '/images/library-vault-1200.webp', size: 'small',
  },
  {
    id: 3, date: '2026.09.12', tag: '阅读现场', title: '把下午三点，留给一页没有读完的书',
    image: '/images/reading-1200.webp', size: 'small',
  },
]

