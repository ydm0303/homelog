import { describe, expect, it } from 'vitest'
import {
  MODULE_DEFS,
  MODULE_ORDER,
  getModuleDef,
  getModuleName
} from '../modules'

describe('module config（去 EAV 化硬编码配置）', () => {
  it('defines the five built-in modules in fixed order', () => {
    expect(MODULE_ORDER).toEqual(['drug', 'todo', 'note', 'idoc', 'sidejob'])
    for (const key of MODULE_ORDER) {
      expect(MODULE_DEFS[key]).toBeTruthy()
      expect(MODULE_DEFS[key].key).toBe(key)
    }
  })

  it('uses the hardcoded module names from the spec', () => {
    expect(getModuleName('drug')).toBe('药品档案')
    expect(getModuleName('todo')).toBe('家庭待办')
    expect(getModuleName('note')).toBe('生活记事相册')
    expect(getModuleName('idoc')).toBe('证件档案')
    expect(getModuleName('sidejob')).toBe('副业')
  })

  it('keeps sortOrder ascending per MODULE_ORDER', () => {
    const orders = MODULE_ORDER.map(key => MODULE_DEFS[key].sortOrder)
    expect(orders).toEqual([...orders].sort((a, b) => a - b))
  })

  it('marks the required fields consistent with the backend contract', () => {
    const drugRequired = MODULE_DEFS.drug.formFields
      .filter(f => f.required)
      .map(f => f.key)
    expect(drugRequired).toEqual(['drugName', 'expireDate'])

    const idocRequired = MODULE_DEFS.idoc.formFields
      .filter(f => f.required)
      .map(f => f.key)
    expect(idocRequired).toEqual(['docType', 'docNumber', 'holderId'])

    for (const key of ['todo', 'note', 'sidejob'] as const) {
      const title = MODULE_DEFS[key].formFields.find(f => f.key === 'title')
      expect(title?.required).toBe(true)
    }
  })

  it('carries select options copied from the legacy field seeds', () => {
    const priority = MODULE_DEFS.todo.formFields.find(f => f.key === 'priority')
    expect(priority?.options?.map(o => o.value)).toEqual(['high', 'medium', 'low'])

    const docType = MODULE_DEFS.idoc.formFields.find(f => f.key === 'docType')
    expect(docType?.options?.map(o => o.value)).toContain('id_card')

    const status = MODULE_DEFS.sidejob.formFields.find(f => f.key === 'status')
    expect(status?.options?.map(o => o.value)).toEqual(['active', 'paused', 'done'])

    const unit = MODULE_DEFS.drug.formFields.find(f => f.key === 'unit')
    expect(unit?.options?.map(o => o.value)).toEqual(['盒', '瓶', '袋', '支', '粒', '贴'])
  })

  it('every module has list columns and detail fields', () => {
    for (const key of MODULE_ORDER) {
      expect(MODULE_DEFS[key].listColumns.length).toBeGreaterThan(0)
      expect(MODULE_DEFS[key].detailFields.length).toBeGreaterThan(0)
    }
  })

  it('falls back for unknown module keys', () => {
    expect(getModuleDef('custom')).toBeUndefined()
    expect(getModuleName('custom')).toBe('custom')
  })
})