import { createStore } from 'vuex'
import user from './modules/user'
import editor from './modules/editor'

export default createStore({
  modules: {
    user,
    editor
  }
})
