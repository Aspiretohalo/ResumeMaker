export default {
  namespaced: true,
  state: () => ({
    resume: null,
    modules: [],
    selectedModule: null,
    isDirty: false,
    saving: false,
    styleConfig: null
  }),
  mutations: {
    SET_RESUME(state, resume) { state.resume = resume },
    SET_MODULES(state, modules) { state.modules = modules },
    UPDATE_MODULE(state, { index, data }) {
      state.modules[index] = { ...state.modules[index], ...data }
      state.isDirty = true
    },
    SET_SELECTED(state, index) { state.selectedModule = index },
    SET_DIRTY(state, val) { state.isDirty = val },
    SET_SAVING(state, val) { state.saving = val },
    SET_STYLE_CONFIG(state, val) { state.styleConfig = val },
    ADD_MODULE(state, mod) { state.modules.push(mod); state.isDirty = true },
    REMOVE_MODULE(state, index) { state.modules.splice(index, 1); state.isDirty = true },
    MOVE_MODULE(state, { from, to }) {
      const item = state.modules.splice(from, 1)[0]
      state.modules.splice(to, 0, item)
      state.isDirty = true
    }
  },
  actions: {
    async loadResume({ commit }, id) {
      const { getResumeDetail } = await import('@/api/resume')
      const data = await getResumeDetail(id)
      commit('SET_RESUME', data)
      commit('SET_MODULES', data.modules || [])
      commit('SET_STYLE_CONFIG', data.styleConfig || null)
      commit('SET_DIRTY', false)
    },
    async saveModules({ state, commit }) {
      if (!state.isDirty || state.saving) return
      commit('SET_SAVING', true)
      try {
        const { saveResumeModules, updateResume } = await import('@/api/resume')
        // Update orderIndex to match current array order before saving
        const modules = state.modules.map((m, i) => ({ ...m, orderIndex: i }))
        await saveResumeModules(state.resume.id, modules)
        if (state.styleConfig) {
          await updateResume(state.resume.id, { styleConfig: state.styleConfig })
        }
        commit('SET_DIRTY', false)
      } finally {
        commit('SET_SAVING', false)
      }
    }
  }
}
