<script setup>
import { ref } from 'vue'

const menuOpen = ref(false)

const closeMenu = () => {
  menuOpen.value = false
}

const careFeatures = [
  {
    number: '01',
    icon: '⌂',
    title: '安心寄养',
    description: '认识附近的寄养家庭，查看服务介绍与照护安排。',
    link: '#foster',
    tone: 'peach',
  },
  {
    number: '02',
    icon: '♡',
    title: '温暖领养',
    description: '为等待新家的小伙伴寻找一份长久、可靠的陪伴。',
    link: '#adoption',
    tone: 'sage',
  },
  {
    number: '03',
    icon: '✿',
    title: '照顾好每一天',
    description: '管理宠物资料与寄养订单，让每次照护都有迹可循。',
    link: '#how-it-works',
    tone: 'butter',
  },
]

const steps = [
  { number: '1', title: '创建宠物档案', description: '记录名字、品种和日常照护需求。' },
  { number: '2', title: '找到合适的帮助', description: '浏览寄养服务，或发布领养档案。' },
  { number: '3', title: '一起安心照顾', description: '跟进订单和申请，让每一步清晰安心。' },
]
</script>

<template>
  <div class="site-shell">
    <header class="topbar">
      <a class="brand" href="#top" aria-label="暖窝首页" @click="closeMenu">
        <span class="brand-mark" aria-hidden="true">
          <svg viewBox="0 0 48 48" fill="none">
            <path d="M24 42c-2.1 0-3.8-.8-6-2.4C11.8 35 8 29.8 8 24.2c0-4.9 3.3-8.5 7.8-8.5 3.2 0 5.3 1.8 8.2 5 2.9-3.2 5-5 8.2-5 4.5 0 7.8 3.6 7.8 8.5 0 5.6-3.8 10.8-10 15.4-2.2 1.6-3.9 2.4-6 2.4Z" fill="currentColor"/>
            <circle cx="15" cy="10" r="4" fill="currentColor"/>
            <circle cx="24" cy="6.5" r="4" fill="currentColor"/>
            <circle cx="33" cy="10" r="4" fill="currentColor"/>
          </svg>
        </span>
        <span class="brand-copy"><strong>暖窝</strong><small>宠物寄养与领养平台</small></span>
      </a>

      <button class="menu-toggle" type="button" :aria-expanded="menuOpen" aria-label="切换导航菜单" @click="menuOpen = !menuOpen">
        <span></span><span></span><span></span>
      </button>

      <nav class="main-nav" :class="{ 'is-open': menuOpen }" aria-label="主导航">
        <a href="#foster" @click="closeMenu">找寄养</a>
        <a href="#adoption" @click="closeMenu">领养小伙伴</a>
        <a href="#how-it-works" @click="closeMenu">平台介绍</a>
      </nav>

      <div class="nav-actions">
        <a class="login-link" href="#get-started">登录</a>
        <a class="button button-small" href="#get-started">加入暖窝 <span aria-hidden="true">↗</span></a>
      </div>
    </header>

    <main id="top">
      <section class="hero section-wrap">
        <div class="hero-copy">
          <div class="eyebrow"><span class="eyebrow-dot"></span> 给每一份陪伴，一个温柔的去处</div>
          <h1>让爱有个<span>暖窝</span></h1>
          <p class="hero-description">无论是短暂出行需要安心寄养，还是想为毛孩子寻找一个家，都可以从这里开始。</p>
          <div class="hero-actions">
            <a class="button" href="#foster">寻找寄养服务 <span aria-hidden="true">→</span></a>
            <a class="text-link" href="#adoption">看看等待领养的小伙伴 <span aria-hidden="true">↗</span></a>
          </div>
          <div class="hero-note"><span class="note-avatars" aria-hidden="true"><i>🐶</i><i>🐱</i><i>🐰</i></span><span>认真照顾每一次相遇</span></div>
        </div>

        <div class="hero-art" aria-label="宠物与温暖小屋插画">
          <div class="sun-shape"></div>
          <div class="art-spark spark-one">✦</div>
          <div class="art-spark spark-two">✿</div>
          <div class="house-card">
            <div class="house-roof"></div>
            <div class="house-body">
              <div class="house-window"><span></span><span></span><span></span><span></span></div>
              <div class="house-door"></div>
            </div>
          </div>
          <div class="pet-portrait dog-portrait"><span>🐶</span><i>♡</i></div>
          <div class="pet-portrait cat-portrait"><span>🐱</span></div>
          <div class="floating-note"><span class="note-check">✓</span><span><b>安心托付</b><small>每一份照顾都被认真对待</small></span></div>
          <div class="ground"></div>
        </div>
        <div class="hero-bottom-mark">WARM HOME <span>•</span> CARE WITH LOVE</div>
      </section>

      <section class="intro-strip section-wrap" aria-label="暖窝服务理念">
        <p>陪伴不止于相遇，<strong>也在每一次细心照料里。</strong></p>
        <span class="strip-flower" aria-hidden="true">✿</span>
      </section>

      <section class="services section-wrap" id="foster">
        <div class="section-heading">
          <div>
            <span class="section-kicker">在暖窝，可以这样开始</span>
            <h2>把照顾与陪伴，安排得妥妥当当</h2>
          </div>
          <a class="text-link desktop-link" href="#how-it-works">了解使用流程 <span aria-hidden="true">→</span></a>
        </div>

        <div class="service-grid">
          <a v-for="feature in careFeatures" :key="feature.number" class="service-card" :class="feature.tone" :href="feature.link">
            <div class="service-card-top"><span class="service-icon">{{ feature.icon }}</span><span class="service-number">{{ feature.number }}</span></div>
            <h3>{{ feature.title }}</h3>
            <p>{{ feature.description }}</p>
            <span class="card-arrow" aria-hidden="true">↗</span>
          </a>
        </div>
      </section>

      <section class="adoption-band section-wrap" id="adoption">
        <div class="adoption-illustration" aria-hidden="true">
          <div class="adoption-blob"></div>
          <span class="adoption-pet pet-one">🐕</span>
          <span class="adoption-pet pet-two">🐈</span>
          <span class="adoption-heart">♡</span>
          <span class="adoption-flower">✿</span>
        </div>
        <div class="adoption-copy">
          <span class="section-kicker">给等待中的它，一个家</span>
          <h2>相遇之后，<br />就是新的开始。</h2>
          <p>每只小动物都值得被温柔以待。浏览领养档案，了解它们的故事，也分享你能给予的爱。</p>
          <a class="button button-cream" href="#get-started">去领养大厅看看 <span aria-hidden="true">→</span></a>
        </div>
        <div class="band-decoration" aria-hidden="true">a little<br />more love</div>
      </section>

      <section class="how section-wrap" id="how-it-works">
        <div class="section-heading centered-heading">
          <span class="section-kicker">简单几步，安心开始</span>
          <h2>每一步，都有暖窝陪着你</h2>
        </div>
        <div class="steps-grid">
          <article v-for="step in steps" :key="step.number" class="step-card">
            <span class="step-number">{{ step.number }}</span>
            <h3>{{ step.title }}</h3>
            <p>{{ step.description }}</p>
          </article>
        </div>
      </section>

      <section class="join-card section-wrap" id="get-started">
        <div class="join-flower" aria-hidden="true">✿</div>
        <div>
          <span class="section-kicker">从今天开始，给爱一个位置</span>
          <h2>欢迎来到暖窝</h2>
          <p>创建宠物档案、发布寄养服务，或寻找等待领养的小伙伴。</p>
        </div>
        <a class="button" href="#top">回到顶部 <span aria-hidden="true">↑</span></a>
      </section>
    </main>

    <footer class="footer section-wrap">
      <a class="brand footer-brand" href="#top">
        <span class="brand-mark" aria-hidden="true">✿</span>
        <span class="brand-copy"><strong>暖窝</strong><small>让爱有个暖窝</small></span>
      </a>
      <span>用心照顾每一份信任</span>
      <span class="copyright">© 2026 暖窝宠物平台</span>
    </footer>
  </div>
</template>
