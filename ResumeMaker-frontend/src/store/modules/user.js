import { login as loginApi, getUserInfo as getUserInfoApi } from '@/api/auth'

export default {
  namespaced: true,
  state: () => ({
    token: localStorage.getItem('token') || '',
    userInfo: null
  }),
  mutations: {
    SET_TOKEN(state, token) {
      state.token = token
      localStorage.setItem('token', token)
    },
    SET_USER_INFO(state, info) {
      state.userInfo = info
    },
    CLEAR_USER(state) {
      state.token = ''
      state.userInfo = null
      localStorage.removeItem('token')
    }
  },
  actions: {
    async login({ commit }, data) {
      const res = await loginApi(data)
      commit('SET_TOKEN', res.token)
      return res.token
    },
    async getUserInfo({ commit }) {
      const info = await getUserInfoApi()
      commit('SET_USER_INFO', info)
      return info
    },
    logout({ commit }) {
      commit('CLEAR_USER')
    }
  }
}
