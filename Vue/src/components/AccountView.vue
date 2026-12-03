<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { state, orders, openLogin, logout, addAddress, updateAddress, removeAddress, setDefaultAddress, claimCoupon, hasCoupon } from '../store.js'
import { COUPONS } from '../data.js'

const router = useRouter()

// ===== 真实统计 =====
const orderCount = computed(() => orders.length)
const spent = computed(() => orders.filter(o => o.status !== 'cancel').reduce((s, o) => s + (o.payAmount ?? o.total), 0))
const points = computed(() => Math.floor(spent.value))

// ===== 弹窗：收货地址 / 优惠券 =====
const modal = ref('') // '' | 'address' | 'coupon'

// ===== 地址表单 =====
const addrFormOpen = ref(false)
const editingAddr = ref(null)
const addrForm = ref({ name: '', phone: '', region: '', detail: '', tag: '家', isDefault: false })
const addrErr = ref('')

function openAddrForm(a = null) {
  if (a) {
    editingAddr.value = a.id
    addrForm.value = { ...a }
  } else {
    editingAddr.value = null
    addrForm.value = { name: '', phone: '', region: '', detail: '', tag: '家', isDefault: false }
  }
  addrErr.value = ''
  addrFormOpen.value = true
}

function saveAddr() {
  const f = addrForm.value
  if (!f.name.trim() || !f.region.trim() || !f.detail.trim()) {
    addrErr.value = '请填写完整的收货人、所在地区与详细地址'
    return
  }
  if (!/^1[3-9]\d{9}$/.test(f.phone)) {
    addrErr.value = '请填写正确的 11 位手机号'
    return
  }
  if (editingAddr.value) {
    updateAddress(editingAddr.value, { ...f })
  } else {
    addAddress({ ...f })
  }
  addrFormOpen.value = false
}
</script>

<template>
 <div>
  <div class="section-head">
    <div>
      <div class="kicker">MY ACCOUNT</div>
      <h2>我的账户</h2>
    </div>
    <div class="sub">个人信息与账户设置</div>
  </div>

  <div class="account-grid">
    <div class="profile-card">
      <div class="mesh"></div>
      <div class="p-avatar">{{ state.loggedIn ? '书' : '客' }}</div>
      <h3>{{ state.loggedIn ? state.user.nickname : '访客用户' }}</h3>
      <div class="p-mail">{{ state.loggedIn ? state.user.account : '尚未登录' }}</div>
      <span class="jwt-badge"><span class="i"></span>{{ state.loggedIn ? '黄金会员 · 已实名认证' : '登录后解锁会员权益' }}</span>
      <div class="p-stats">
        <div><b>{{ state.loggedIn ? orderCount : '—' }}</b><span>累计订单</span></div>
        <div><b>{{ state.loggedIn ? points.toLocaleString() : '—' }}</b><span>积分</span></div>
        <div><b>{{ state.loggedIn ? state.coupons.length : '—' }}</b><span>优惠券</span></div>
      </div>
    </div>

    <div class="settings-card">
      <div v-if="!state.loggedIn" class="set-row" @click="openLogin">
        <div class="s-ic">🔐</div>
        <div class="s-txt"><b>登录 / 注册</b><span>登录后查看订单与会员信息</span></div>
        <span class="chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="18" height="18"><polyline points="9 18 15 12 9 6"/></svg></span>
      </div>
      <div class="set-row" @click="router.push('/orders')">
        <div class="s-ic">📋</div>
        <div class="s-txt"><b>我的订单</b><span>查看全部订单状态</span></div>
        <span class="chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="18" height="18"><polyline points="9 18 15 12 9 6"/></svg></span>
      </div>
      <div class="set-row" @click="modal = 'address'">
        <div class="s-ic">📍</div>
        <div class="s-txt"><b>收货地址</b><span>已保存 {{ state.addresses.length }} 个地址</span></div>
        <span class="chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="18" height="18"><polyline points="9 18 15 12 9 6"/></svg></span>
      </div>
      <div class="set-row" @click="modal = 'coupon'">
        <div class="s-ic">🎟️</div>
        <div class="s-txt"><b>优惠券</b><span>{{ state.coupons.length }} 张可用</span></div>
        <span class="chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="18" height="18"><polyline points="9 18 15 12 9 6"/></svg></span>
      </div>
      <div v-if="state.loggedIn" class="set-row" @click="logout(); router.push('/')">
        <div class="s-ic">🚪</div>
        <div class="s-txt"><b>退出登录</b><span>退出当前账号</span></div>
        <span class="chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="18" height="18"><polyline points="9 18 15 12 9 6"/></svg></span>
      </div>
    </div>
  </div>

  <!-- 收货地址管理弹窗 -->
  <div v-if="modal === 'address'" class="modal show" @click.self="modal = ''">
    <div class="modal-card" style="width:560px;max-height:88vh;overflow-y:auto;">
      <button class="modal-close" @click="modal = ''">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" width="18" height="18"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
      </button>
      <h3>收货地址管理</h3>
      <div class="m-sub">新增 / 编辑 / 删除常用收货地址</div>

      <div v-if="!addrFormOpen">
        <div v-if="state.addresses.length === 0" class="cart-empty" style="padding:30px 0;"><p>暂无地址，点击下方按钮添加</p></div>
        <div v-for="a in state.addresses" :key="a.id" class="addr-row">
          <div class="ar-main">
            <b>{{ a.name }}</b>
            <span class="ar-phone">{{ a.phone }}</span>
            <span v-if="a.tag" class="ac-tag">{{ a.tag }}</span>
            <span v-if="a.isDefault" class="ac-tag def">默认</span>
            <div class="ar-detail">{{ a.region }} {{ a.detail }}</div>
          </div>
          <div class="ar-ops">
            <button v-if="!a.isDefault" class="btn btn-ghost-dark btn-sm" @click="setDefaultAddress(a.id)">设为默认</button>
            <button class="btn btn-ghost-dark btn-sm" @click="openAddrForm(a)">编辑</button>
            <button class="btn btn-sm" style="color:var(--accent)" @click="removeAddress(a.id)">删除</button>
          </div>
        </div>
        <button class="btn btn-primary" style="margin-top:14px;" @click="openAddrForm()">+ 新增地址</button>
      </div>

      <div v-else>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:14px;">
          <div class="field"><label>收货人</label><input v-model="addrForm.name" placeholder="姓名" /></div>
          <div class="field"><label>手机号</label><input v-model="addrForm.phone" maxlength="11" placeholder="11位手机号" /></div>
        </div>
        <div class="field"><label>所在地区</label><input v-model="addrForm.region" placeholder="如：北京市 朝阳区" /></div>
        <div class="field"><label>详细地址</label><input v-model="addrForm.detail" placeholder="街道、门牌号等" /></div>
        <div style="display:flex;align-items:center;gap:18px;">
          <div class="field" style="margin:0;flex:1;"><label>标签</label>
            <select v-model="addrForm.tag" style="width:100%;">
              <option value="家">家</option>
              <option value="公司">公司</option>
              <option value="学校">学校</option>
            </select>
          </div>
          <label class="check-row" style="margin:14px 0 0;">
            <input v-model="addrForm.isDefault" type="checkbox" />
            <span>设为默认地址</span>
          </label>
        </div>
        <div v-if="addrErr" class="field-err">{{ addrErr }}</div>
        <div style="display:flex;gap:10px;margin-top:16px;">
          <button class="btn btn-primary" @click="saveAddr">保存</button>
          <button class="btn btn-ghost-dark" @click="addrFormOpen = false">返回</button>
        </div>
      </div>
    </div>
  </div>

  <!-- 优惠券弹窗 -->
  <div v-if="modal === 'coupon'" class="modal show" @click.self="modal = ''">
    <div class="modal-card" style="width:520px;max-height:88vh;overflow-y:auto;">
      <button class="modal-close" @click="modal = ''">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" width="18" height="18"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
      </button>
      <h3>领券中心</h3>
      <div class="m-sub">领取后可在结算时抵扣使用</div>

      <div v-for="c in COUPONS" :key="c.id" class="coupon-card" :class="{ owned: hasCoupon(c.id) }">
        <div class="cc-left">
          <b>¥{{ c.off }}</b>
          <span>满 {{ c.min }} 可用</span>
        </div>
        <div class="cc-mid">
          <div class="cc-name">{{ c.name }} <em class="cc-tag">{{ c.tag }}</em></div>
          <div class="cc-desc">{{ c.desc }}</div>
        </div>
        <button
          class="btn btn-sm"
          :class="hasCoupon(c.id) ? 'btn-ghost-dark' : 'btn-primary'"
          :disabled="hasCoupon(c.id)"
          @click="claimCoupon(c.id)"
        >{{ hasCoupon(c.id) ? '已领取' : '立即领取' }}</button>
      </div>
    </div>
  </div>
 </div>
</template>
