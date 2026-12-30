// 模块状态管理（去 EAV 化后为纯静态配置，不再请求后端元数据接口）
//
// 5 个内置模块固定启用、固定排序（drug → todo → note → idoc → sidejob），
// 模块定义来自 @/config/modules；保留 useModuleStore 名字与
// enabledModules/homeModules 兼容属性，引用方无需改动数据形状。
import { defineStore } from 'pinia'
import { MODULE_DEFS, MODULE_ORDER, getModuleDef } from '@/config/modules'
import type { ModuleDef } from '@/config/modules'

/** 菜单/首页等场景使用的轻量模块信息 */
export interface StaticModuleInfo {
  moduleKey: string
  name: string
  sortOrder: number
}

// 由 MODULE_DEFS 生成的固定模块数组（按 sortOrder 升序）
const STATIC_MODULES: StaticModuleInfo[] = MODULE_ORDER.map(moduleKey => ({
  moduleKey,
  name: MODULE_DEFS[moduleKey].name,
  sortOrder: MODULE_DEFS[moduleKey].sortOrder
}))

/** 按 moduleKey 取模块定义（静态，无请求）；未知 key 返回 undefined */
export function getModuleByKey(moduleKey: string): ModuleDef | undefined {
  return getModuleDef(moduleKey)
}

export const useModuleStore = defineStore('module', () => {
  const modules = STATIC_MODULES
  const allModules = STATIC_MODULES

  // 兼容属性：全部模块恒启用、恒在首页展示
  const enabledModules = STATIC_MODULES
  const homeModules = STATIC_MODULES

  return {
    modules,
    allModules,
    enabledModules,
    homeModules,
    getModuleByKey
  }
})