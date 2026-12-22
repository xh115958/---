/* ==========================================================================
   演示数据（Mock）—— 与后端接口字段一一对应，接真实后端时只需关闭 mock
   ========================================================================== */

export const canteens = [
  {
    id: 'c1',
    name: '桂香园',
    alias: '第一食堂',
    desc: '早餐与家常菜的主场，1F 面食窗口早上 6:30 就开火。',
    windows: 48,
    rating: 4.5,
    dishes: 46,
    accent: '#F05423',
    soft: '#FFF0E7',
    tags: ['早餐', '面食', '家常'],
    hours: '06:30 - 20:30'
  },
  {
    id: 'c2',
    name: '桃李苑',
    alias: '第二食堂',
    desc: '轻食角与铁板区最受欢迎，减脂期同学的第二食堂。',
    windows: 36,
    rating: 4.6,
    dishes: 38,
    accent: '#4F7A5B',
    soft: '#EDF3ED',
    tags: ['轻食', '铁板', '快餐'],
    hours: '07:00 - 21:00'
  },
  {
    id: 'c3',
    name: '风味苑',
    alias: '第三食堂',
    desc: '川湘风味聚集地，重口同学排队也愿意等。',
    windows: 42,
    rating: 4.7,
    dishes: 42,
    accent: '#C19342',
    soft: '#FDF3DF',
    tags: ['川湘', '湘味', '家常'],
    hours: '10:30 - 21:30'
  }
]

export const categories = ['全部', '家常', '川湘', '面食', '轻食', '快餐', '面点', '早餐']

export const tags = ['重口', '清淡', '减脂', '素食', '高蛋白', '下饭', '高人气', '性价比', '新品']

/* -------------------------------------------------------------------------- */
/*                                  菜品数据                                   */
/* -------------------------------------------------------------------------- */

export const dishes = [
  {
    id: 'd1',
    name: '麻辣香锅',
    image: '/img/malaxiangguo.jpg',
    price: 16,
    canteenId: 'c1',
    canteenName: '桂香园',
    floor: '2F',
    window: '川湘小炒 · 3 号窗口',
    category: '川湘',
    tags: ['重口', '高人气', '下饭'],
    spicy: 4,
    rating: 4.8,
    dimensions: { taste: 4.9, portion: 4.6, hygiene: 4.7 },
    reviewCount: 328,
    saleCount: 1286,
    calorie: 720,
    desc: '现点现炒，底料用二荆条与汉源花椒自炒，藕片、土豆片、午餐肉、西兰花可自选搭配，微辣也很过瘾。',
    recommend: '你最近给川湘菜打了 5 次 4 星以上',
    status: 'on',
    isNew: false
  },
  {
    id: 'd2',
    name: '番茄牛腩面',
    image: '/img/fanqieniunanmian.jpg',
    price: 14,
    canteenId: 'c1',
    canteenName: '桂香园',
    floor: '1F',
    window: '面食档 · 6 号窗口',
    category: '面食',
    tags: ['清淡', '高蛋白', '下饭'],
    spicy: 1,
    rating: 4.7,
    dimensions: { taste: 4.8, portion: 4.5, hygiene: 4.8 },
    reviewCount: 256,
    saleCount: 964,
    calorie: 560,
    desc: '牛腩炖足 3 小时，番茄熬到起沙，宽面现擀，汤头酸甜浓稠，冬天来一碗很舒服。',
    recommend: '偏好清淡面食的同学中好评率 94%',
    status: 'on',
    isNew: false
  },
  {
    id: 'd3',
    name: '黄焖鸡米饭',
    image: '/img/huangmenji.jpg',
    price: 15,
    canteenId: 'c2',
    canteenName: '桃李苑',
    floor: '1F',
    window: '快餐区 · 9 号窗口',
    category: '快餐',
    tags: ['下饭', '高人气', '性价比'],
    spicy: 2,
    rating: 4.5,
    dimensions: { taste: 4.6, portion: 4.8, hygiene: 4.4 },
    reviewCount: 412,
    saleCount: 1673,
    calorie: 680,
    desc: '鸡腿肉切块焖到入味，香菇吸饱酱汁，米饭免费续一次，是赶课间隙的稳妥选择。',
    recommend: '全站热销第 2，午餐时段复购率 61%',
    status: 'on',
    isNew: false
  },
  {
    id: 'd4',
    name: '酸菜鱼',
    image: '/img/suancaiyu.jpg',
    price: 22,
    canteenId: 'c3',
    canteenName: '风味苑',
    floor: '2F',
    window: '川味档 · 2 号窗口',
    category: '川湘',
    tags: ['重口', '高蛋白', '高人气'],
    spicy: 4,
    rating: 4.9,
    dimensions: { taste: 4.9, portion: 4.4, hygiene: 4.8 },
    reviewCount: 198,
    saleCount: 742,
    calorie: 480,
    desc: '黑鱼现片，酸菜是自家坛子腌的，汤底带一点胡椒香，鱼片滑嫩无刺。',
    recommend: '本周好评率 96%，同窗口热销第 1',
    status: 'on',
    isNew: false
  },
  {
    id: 'd5',
    name: '轻食沙拉碗',
    image: '/img/shala.jpg',
    price: 18,
    canteenId: 'c2',
    canteenName: '桃李苑',
    floor: '1F',
    window: '轻食角 · 12 号窗口',
    category: '轻食',
    tags: ['减脂', '清淡', '高蛋白'],
    spicy: 0,
    rating: 4.4,
    dimensions: { taste: 4.2, portion: 4.3, hygiene: 4.9 },
    reviewCount: 143,
    saleCount: 528,
    calorie: 320,
    desc: '鸡胸低温慢煮再煎香，配牛油果、藜麦与油醋汁，可加 3 元换成三文鱼。',
    recommend: '和你口味相近的 12 位同学减脂期常点',
    status: 'on',
    isNew: true
  },
  {
    id: 'd6',
    name: '手工三鲜水饺',
    image: '/img/shuijiao.jpg',
    price: 12,
    canteenId: 'c1',
    canteenName: '桂香园',
    floor: '1F',
    window: '面点档 · 2 号窗口',
    category: '面点',
    tags: ['性价比', '清淡'],
    spicy: 0,
    rating: 4.6,
    dimensions: { taste: 4.7, portion: 4.5, hygiene: 4.6 },
    reviewCount: 221,
    saleCount: 806,
    calorie: 520,
    desc: '每天 10 点和 16 点现包，皮薄馅大，三鲜是猪肉、虾仁与韭菜。',
    recommend: '面点类目里性价比评分第 1',
    status: 'on',
    isNew: false
  },
  {
    id: 'd7',
    name: '铁板烤肉饭',
    image: '/img/tieban.jpg',
    price: 17,
    canteenId: 'c2',
    canteenName: '桃李苑',
    floor: '2F',
    window: '铁板区 · 4 号窗口',
    category: '快餐',
    tags: ['重口', '高人气'],
    spicy: 3,
    rating: 4.6,
    dimensions: { taste: 4.7, portion: 4.6, hygiene: 4.3 },
    reviewCount: 289,
    saleCount: 1102,
    calorie: 760,
    desc: '铁板现煎带焦香，酱汁偏甜辣，配洋葱与青椒圈解腻。',
    recommend: '晚餐时段热度上升最快',
    status: 'on',
    isNew: false
  },
  {
    id: 'd8',
    name: '糖醋里脊',
    image: '/img/tangculiji.jpg',
    price: 16,
    canteenId: 'c3',
    canteenName: '风味苑',
    floor: '1F',
    window: '家常档 · 8 号窗口',
    category: '家常',
    tags: ['下饭', '高人气'],
    spicy: 0,
    rating: 4.3,
    dimensions: { taste: 4.4, portion: 4.2, hygiene: 4.4 },
    reviewCount: 176,
    saleCount: 694,
    calorie: 640,
    desc: '外脆里嫩，糖醋汁挂得薄，不会太腻，适合配一碗白饭。',
    recommend: '甜口偏好同学的高频选择',
    status: 'on',
    isNew: false
  },
  {
    id: 'd9',
    name: '番茄炒蛋盖饭',
    image: '/img/fanqiechaodan.jpg',
    price: 11,
    canteenId: 'c1',
    canteenName: '桂香园',
    floor: '1F',
    window: '家常档 · 5 号窗口',
    category: '家常',
    tags: ['性价比', '清淡'],
    spicy: 0,
    rating: 4.2,
    dimensions: { taste: 4.3, portion: 4.1, hygiene: 4.3 },
    reviewCount: 305,
    saleCount: 1320,
    calorie: 540,
    desc: '蛋液炒得嫩，番茄出汁足，汤汁拌饭是很多人的固定选项。',
    recommend: '预算 12 元以内评分最高',
    status: 'on',
    isNew: false
  },
  {
    id: 'd10',
    name: '鸡汤小馄饨',
    image: '/img/xiaohundun.jpg',
    price: 9,
    canteenId: 'c1',
    canteenName: '桂香园',
    floor: '1F',
    window: '早餐档 · 1 号窗口',
    category: '早餐',
    tags: ['清淡', '性价比'],
    spicy: 0,
    rating: 4.7,
    dimensions: { taste: 4.8, portion: 4.2, hygiene: 4.8 },
    reviewCount: 168,
    saleCount: 612,
    calorie: 280,
    desc: '鸡架吊汤，皮薄如纸，撒蛋皮丝与紫菜，早餐窗口 6:30 开卖。',
    recommend: '7:00-8:30 复购率最高的暖胃选择',
    status: 'on',
    isNew: false
  },
  {
    id: 'd11',
    name: '干锅花菜',
    image: '/img/huacai.jpg',
    price: 13,
    canteenId: 'c3',
    canteenName: '风味苑',
    floor: '2F',
    window: '湘味档 · 5 号窗口',
    category: '川湘',
    tags: ['素食', '下饭', '重口'],
    spicy: 3,
    rating: 4.5,
    dimensions: { taste: 4.6, portion: 4.4, hygiene: 4.5 },
    reviewCount: 154,
    saleCount: 588,
    calorie: 410,
    desc: '花菜煸到边缘微焦，五花肉只做提香，可以要求纯素版本。',
    recommend: '素食标签里口味评分最高的菜',
    status: 'on',
    isNew: false
  },
  {
    id: 'd12',
    name: '卤肉饭',
    image: '/img/luroufan.jpg',
    price: 14,
    canteenId: 'c2',
    canteenName: '桃李苑',
    floor: '1F',
    window: '台式档 · 7 号窗口',
    category: '快餐',
    tags: ['下饭', '高人气'],
    spicy: 1,
    rating: 4.4,
    dimensions: { taste: 4.5, portion: 4.5, hygiene: 4.2 },
    reviewCount: 233,
    saleCount: 918,
    calorie: 700,
    desc: '卤肉卤了整晚，配半颗卤蛋与腌黄瓜，酱汁可以多要一勺。',
    recommend: '和你口味相近的同学本周点了 6 次',
    status: 'on',
    isNew: false
  }
]

/* -------------------------------------------------------------------------- */
/*                                  评价数据                                   */
/* -------------------------------------------------------------------------- */

const avatarPalette = ['#F05423', '#4F7A5B', '#C19342', '#6B7FA3', '#A7596E', '#5C8374']

function avatarOf(name, i = 0) {
  return avatarPalette[(name.charCodeAt(0) + i) % avatarPalette.length]
}

export const reviews = [
  {
    id: 'r1',
    dishId: 'd1',
    dishName: '麻辣香锅',
    userName: '小鹿同学',
    userLevel: '美食家 Lv.4',
    rating: 5,
    dimensions: { taste: 5, portion: 5, hygiene: 4 },
    content:
      '底料够味，藕片和土豆片都是现炒的，不是提前炒好放在保温桶里的那种。辣度选微辣也很过瘾，两个人分一份刚好。',
    images: ['/img/malaxiangguo.jpg'],
    likes: 62,
    liked: false,
    time: '2 小时前',
    status: 'approved',
    reply: '谢谢同学！我们每天 10:30 现炒底料，欢迎常来～'
  },
  {
    id: 'r2',
    dishId: 'd1',
    dishName: '麻辣香锅',
    userName: '阿柴',
    userLevel: '常客 Lv.2',
    rating: 4,
    dimensions: { taste: 5, portion: 4, hygiene: 4 },
    content: '分量很足，就是 12 点排队要 15 分钟，建议错峰或者 11:30 之前来。',
    images: [],
    likes: 18,
    liked: false,
    time: '昨天 12:20',
    status: 'approved',
    reply: ''
  },
  {
    id: 'r3',
    dishId: 'd2',
    dishName: '番茄牛腩面',
    userName: '三食堂常客',
    userLevel: '美食家 Lv.5',
    rating: 5,
    dimensions: { taste: 5, portion: 4, hygiene: 5 },
    content: '牛腩炖得很烂，番茄味很浓不是番茄酱调出来的，面条筋道。冬天喝一碗从头暖到脚。',
    images: ['/img/fanqieniunanmian.jpg'],
    likes: 47,
    liked: false,
    time: '3 小时前',
    status: 'approved',
    reply: '牛腩每天 6 点开始炖，谢谢认可！'
  },
  {
    id: 'r4',
    dishId: 'd3',
    dishName: '黄焖鸡米饭',
    userName: '江边的风',
    userLevel: '常客 Lv.3',
    rating: 5,
    dimensions: { taste: 5, portion: 5, hygiene: 4 },
    content: '鸡肉嫩，汤汁拌饭一绝，米饭还能免费加一次，男生也够吃。',
    images: [],
    likes: 35,
    liked: false,
    time: '昨天 18:40',
    status: 'approved',
    reply: '谢谢支持，米饭管够！'
  },
  {
    id: 'r5',
    dishId: 'd4',
    dishName: '酸菜鱼',
    userName: '一只团子',
    userLevel: '美食家 Lv.6',
    rating: 5,
    dimensions: { taste: 5, portion: 4, hygiene: 5 },
    content: '鱼片滑嫩基本没有刺，酸菜够酸，汤都能喝完。22 块在学校里算贵但值得。',
    images: ['/img/suancaiyu.jpg'],
    likes: 88,
    liked: false,
    time: '今天 11:05',
    status: 'approved',
    reply: ''
  },
  {
    id: 'r6',
    dishId: 'd5',
    dishName: '轻食沙拉碗',
    userName: '减脂中的 Lily',
    userLevel: '新朋友 Lv.1',
    rating: 4,
    dimensions: { taste: 4, portion: 4, hygiene: 5 },
    content: '鸡胸不柴，油醋汁很清爽，减脂期吃了两周没腻。希望可以多一点免费加生菜的选项。',
    images: ['/img/shala.jpg'],
    likes: 26,
    liked: false,
    time: '今天 12:35',
    status: 'approved',
    reply: '已反馈给窗口，下周起加 3 元可加双份生菜～'
  },
  {
    id: 'r7',
    dishId: 'd8',
    dishName: '糖醋里脊',
    userName: '甜甜圈',
    userLevel: '常客 Lv.2',
    rating: 3,
    dimensions: { taste: 3, portion: 4, hygiene: 4 },
    content: '这次外壳有点软了，可能是出餐放了一会儿，味道还是不错的，希望高峰期也能保证酥脆。',
    images: [],
    likes: 12,
    liked: false,
    time: '昨天 12:10',
    status: 'approved',
    reply: '抱歉同学，高峰期我们改成小批量多批次出餐，欢迎再来试试。'
  },
  {
    id: 'r8',
    dishId: 'd9',
    dishName: '番茄炒蛋盖饭',
    userName: '搬砖小李',
    userLevel: '常客 Lv.4',
    rating: 4,
    dimensions: { taste: 4, portion: 5, hygiene: 4 },
    content: '11 块吃到饱，食堂之光。汤汁多一点会更好。',
    images: [],
    likes: 41,
    liked: false,
    time: '2 天前',
    status: 'approved',
    reply: ''
  },
  {
    id: 'r9',
    dishId: 'd10',
    dishName: '鸡汤小馄饨',
    userName: '早八战神',
    userLevel: '常客 Lv.3',
    rating: 5,
    dimensions: { taste: 5, portion: 4, hygiene: 5 },
    content: '汤头清甜，馄饨皮薄得能看见馅，配一根油条 12 块搞定早餐。',
    images: ['/img/xiaohundun.jpg'],
    likes: 33,
    liked: false,
    time: '今天 07:40',
    status: 'approved',
    reply: ''
  },
  {
    id: 'r10',
    dishId: 'd6',
    dishName: '手工三鲜水饺',
    userName: '北方来的',
    userLevel: '美食家 Lv.4',
    rating: 5,
    dimensions: { taste: 5, portion: 5, hygiene: 5 },
    content: '皮薄馅大，三鲜的味道很像家里的，蘸醋加一点辣油是标准吃法。',
    images: ['/img/shuijiao.jpg'],
    likes: 29,
    liked: false,
    time: '3 天前',
    status: 'approved',
    reply: '每天 10 点、16 点现包，欢迎来吃刚出锅的！'
  },
  {
    id: 'r11',
    dishId: 'd12',
    dishName: '卤肉饭',
    userName: '干饭王',
    userLevel: '常客 Lv.5',
    rating: 5,
    dimensions: { taste: 5, portion: 5, hygiene: 4 },
    content: '卤肉给得很实在，卤蛋入味，腌黄瓜解腻，14 块很值。',
    images: [],
    likes: 22,
    liked: false,
    time: '昨天 11:50',
    status: 'approved',
    reply: ''
  },
  {
    id: 'r12',
    dishId: 'd7',
    dishName: '铁板烤肉饭',
    userName: '铁板爱好者',
    userLevel: '美食家 Lv.3',
    rating: 5,
    dimensions: { taste: 5, portion: 5, hygiene: 4 },
    content: '出锅带焦香，酱汁甜辣，配的青椒很解腻。一定要趁热吃。',
    images: ['/img/tieban.jpg'],
    likes: 19,
    liked: false,
    time: '2 天前',
    status: 'approved',
    reply: ''
  },
  /* -------- 待审核（管理端审核工作台用） -------- */
  {
    id: 'r13',
    dishId: 'd3',
    dishName: '黄焖鸡米饭',
    userName: '匿名用户',
    userLevel: '新朋友 Lv.1',
    rating: 1,
    dimensions: { taste: 1, portion: 2, hygiene: 2 },
    content: '难吃死了，窗口阿姨态度也差，别去别去。',
    images: [],
    likes: 3,
    liked: false,
    time: '今天 12:52',
    status: 'pending',
    reply: '',
    risk: '情绪化表达，缺少具体事实描述'
  },
  {
    id: 'r14',
    dishId: 'd1',
    dishName: '麻辣香锅',
    userName: '过路同学',
    userLevel: '常客 Lv.2',
    rating: 2,
    dimensions: { taste: 3, portion: 2, hygiene: 2 },
    content: '今天这份分量明显比上次少，土豆片只有三片，希望窗口注意下出餐标准。',
    images: [],
    likes: 7,
    liked: false,
    time: '今天 12:47',
    status: 'pending',
    reply: '',
    risk: '含具体描述，建议通过并转商家处理'
  },
  {
    id: 'r15',
    dishId: 'd4',
    dishName: '酸菜鱼',
    userName: '匿名用户',
    userLevel: '新朋友 Lv.1',
    rating: 1,
    dimensions: { taste: 1, portion: 1, hygiene: 1 },
    content: '吃完肚子不舒服，不知道是不是这道菜的问题，建议查一下。',
    images: [],
    likes: 11,
    liked: false,
    time: '今天 13:10',
    status: 'pending',
    reply: '',
    risk: '涉及食品安全，需人工核实后处理'
  },
  {
    id: 'r16',
    dishId: 'd5',
    dishName: '轻食沙拉碗',
    userName: '夜跑的人',
    userLevel: '常客 Lv.3',
    rating: 5,
    dimensions: { taste: 5, portion: 4, hygiene: 5 },
    content: '晚上训练完来一份刚好，希望窗口能开到 20:30 之后。',
    images: [],
    likes: 5,
    liked: false,
    time: '今天 19:20',
    status: 'pending',
    reply: '',
    risk: '正常评价，可直接通过'
  }
]

/* -------------------------------------------------------------------------- */
/*                              用户 / 个人画像                                */
/* -------------------------------------------------------------------------- */

export const demoAccounts = [
  {
    account: '20230001',
    password: '123456',
    role: 'student',
    nickname: '亢同学',
    avatar: '#F05423',
    studentNo: '20230001',
    college: '软件工程 · 2023 级',
    level: '美食家 Lv.4',
    points: 1260
  },
  {
    account: 'merchant01',
    password: '123456',
    role: 'merchant',
    nickname: '桂香园 · 川湘小炒',
    avatar: '#4F7A5B',
    college: '桂香园 2F · 3 号窗口',
    level: '商家账号',
    points: 0
  },
  {
    account: 'admin',
    password: '123456',
    role: 'admin',
    nickname: '系统管理员',
    avatar: '#1F1A14',
    college: '后勤饮食服务中心',
    level: '管理员',
    points: 0
  }
]

export const persona = {
  radar: [
    { key: '辣度偏好', value: 78 },
    { key: '清淡倾向', value: 62 },
    { key: '肉食偏好', value: 70 },
    { key: '性价比', value: 88 },
    { key: '甜口', value: 34 },
    { key: '尝鲜度', value: 56 }
  ],
  summary:
    '你是一个典型的「重口 + 实惠」型选手：川湘菜评分普遍高于均值 0.6 分，人均花费集中在 12-18 元区间，早餐更偏爱热汤类。',
  tags: ['川湘爱好者', '性价比党', '面食控'],
  budget: '12 - 18 元',
  reviews: 27,
  favorites: 8,
  monthly: [3, 5, 4, 8, 6, 9, 7]
}

export const userRows = [
  { id: 'u1', name: '亢同学', account: '20230001', role: '学生', college: '软件工程', reviews: 27, status: '正常', joined: '2025-09-01' },
  { id: 'u2', name: '小鹿同学', account: '20230117', role: '学生', college: '汉语言文学', reviews: 64, status: '正常', joined: '2025-09-03' },
  { id: 'u3', name: '一只团子', account: '20220208', role: '学生', college: '视觉传达', reviews: 51, status: '正常', joined: '2025-09-05' },
  { id: 'u4', name: '阿柴', account: '20230456', role: '学生', college: '电子商务', reviews: 12, status: '正常', joined: '2025-09-12' },
  { id: 'u5', name: '匿名用户_8823', account: '20239911', role: '学生', college: '未填写', reviews: 3, status: '限制中', joined: '2025-11-20' },
  { id: 'u6', name: '桂香园 · 川湘小炒', account: 'merchant01', role: '商家', college: '桂香园 2F', reviews: 0, status: '正常', joined: '2025-08-20' },
  { id: 'u7', name: '桃李苑 · 轻食角', account: 'merchant02', role: '商家', college: '桃李苑 1F', reviews: 0, status: '正常', joined: '2025-08-20' },
  { id: 'u8', name: '系统管理员', account: 'admin', role: '管理员', college: '饮食服务中心', reviews: 0, status: '正常', joined: '2025-08-01' }
]

/* -------------------------------------------------------------------------- */
/*                                  统计看板                                   */
/* -------------------------------------------------------------------------- */

export const platformStats = {
  canteens: 3,
  dishes: 126,
  reviews: 9732,
  goodRate: '92.4%'
}

export const merchantOverview = {
  kpis: [
    { label: '平均评分', value: '4.72', delta: '+0.08', tone: 'brand' },
    { label: '本月评价', value: '168', delta: '+23', tone: 'sage' },
    { label: '好评率', value: '92.4%', delta: '+1.6%', tone: 'gold' },
    { label: '待回复差评', value: '3', delta: '-2', tone: 'ink' }
  ],
  trend: [
    { date: '12-08', rate: 89.2, count: 18 },
    { date: '12-09', rate: 90.5, count: 24 },
    { date: '12-10', rate: 88.7, count: 21 },
    { date: '12-11', rate: 91.8, count: 29 },
    { date: '12-12', rate: 92.4, count: 26 },
    { date: '12-13', rate: 93.1, count: 31 },
    { date: '12-14', rate: 92.4, count: 19 }
  ],
  keywords: [
    { word: '分量足', count: 42 },
    { word: '出餐快', count: 31 },
    { word: '有点咸', count: 18 },
    { word: '排队久', count: 15 },
    { word: '性价比高', count: 27 },
    { word: '服务好', count: 22 },
    { word: '偏油', count: 9 }
  ],
  hotDishes: [
    { name: '麻辣香锅', count: 328, rating: 4.8 },
    { name: '番茄牛腩面', count: 256, rating: 4.7 },
    { name: '手工三鲜水饺', count: 221, rating: 4.6 },
    { name: '番茄炒蛋盖饭', count: 305, rating: 4.2 }
  ]
}

export const adminOverview = {
  kpis: [
    { label: '注册用户', value: '2,846', delta: '+126 本月', tone: 'brand' },
    { label: '在售菜品', value: '126', delta: '3 个窗口新增', tone: 'sage' },
    { label: '累计评价', value: '9,732', delta: '+412 本周', tone: 'gold' },
    { label: '待审核', value: '8', delta: '需 24h 内处理', tone: 'ink' }
  ],
  hotDishes: [
    { name: '黄焖鸡米饭', value: 1673 },
    { name: '番茄炒蛋盖饭', value: 1320 },
    { name: '麻辣香锅', value: 1286 },
    { name: '铁板烤肉饭', value: 1102 },
    { name: '番茄牛腩面', value: 964 },
    { name: '卤肉饭', value: 918 }
  ],
  ratingDist: [
    { name: '5 星', value: 58 },
    { name: '4 星', value: 24 },
    { name: '3 星', value: 11 },
    { name: '2 星', value: 5 },
    { name: '1 星', value: 2 }
  ],
  canteenSatisfaction: {
    indicators: ['味道', '卫生', '价格', '分量', '服务'],
    series: [
      { name: '桂香园', values: [88, 90, 94, 86, 84] },
      { name: '桃李苑', values: [90, 92, 85, 92, 88] },
      { name: '风味苑', values: [94, 88, 80, 90, 86] }
    ]
  },
  trend: [
    { date: '12-01', value: 268 },
    { date: '12-02', value: 312 },
    { date: '12-03', value: 287 },
    { date: '12-04', value: 341 },
    { date: '12-05', value: 396 },
    { date: '12-06', value: 302 },
    { date: '12-07', value: 275 },
    { date: '12-08', value: 358 },
    { date: '12-09', value: 412 },
    { date: '12-10', value: 389 },
    { date: '12-11', value: 431 },
    { date: '12-12', value: 468 },
    { date: '12-13', value: 402 },
    { date: '12-14', value: 376 }
  ]
}

export { avatarOf }