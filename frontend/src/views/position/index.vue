<template>
  <div class="position-management">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>岗位管理</span>
          <el-button 
            v-if="canOperate('position:create')" 
            type="primary" 
            @click="handleAdd"
          >
            新增岗位
          </el-button>
        </div>
      </template>
      <div class="search-bar" style="margin-bottom: 16px;">
        <el-form :inline="true" :model="searchForm" class="demo-form-inline">
          <el-form-item label="岗位名称">
            <el-input v-model="searchForm.name" placeholder="请输入岗位名称" clearable style="width: 200px;" @keyup.enter="handleSearch" @clear="handleSearch" />
          </el-form-item>
          <el-form-item label="部门">
            <el-select v-model="searchForm.departmentId" placeholder="全部" clearable style="width: 150px;" @change="handleSearch">
              <el-option label="全部" :value="null" />
              <el-option
                v-for="dept in departmentOptions"
                :key="dept.id"
                :label="dept.name"
                :value="dept.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 120px;" @change="handleSearch">
              <el-option label="全部" :value="null" />
              <el-option label="启用" :value="1" />
              <el-option label="禁用" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">搜索</el-button>
            <el-button @click="handleReset">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <el-table :data="filteredList" style="width: 100%" border stripe table-layout="fixed">
        <el-table-column prop="name" label="岗位名称" show-overflow-tooltip>
          <template #default="scope">
            {{ displayText(scope.row.name) }}
          </template>
        </el-table-column>
        <el-table-column label="所属部门" width="180" show-overflow-tooltip>
          <template #default="scope">
            {{ displayText(getDeptName(scope.row.departmentId)) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <template v-if="statusKindOf(scope.row) === 'empty'">
              <span>{{ statusTextOf(scope.row) }}</span>
            </template>
            <template v-else>
              <el-tag :type="statusTypeOf(scope.row)">{{ statusTextOf(scope.row) }}</el-tag>
              <el-button 
                v-if="canOperate('position:edit')" 
                size="small" 
                link 
                type="primary" 
                style="margin-left: 4px;"
                :loading="quickToggleLoadingIds.has(scope.row.id)"
                :disabled="quickToggleLoadingIds.has(scope.row.id)"
                @click.stop="handleQuickToggleStatus(scope.row)"
              >
                {{ scope.row.status === 1 ? '禁用' : '启用' }}
              </el-button>
            </template>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180">
          <template #default="scope">
            {{ displayDateTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="scope">
            <div class="action-buttons">
              <el-button v-if="canOperate('position:edit')" size="small" @click="handleEdit(scope.row)">编辑</el-button>
              <el-button v-if="canOperate('position:delete')" size="small" type="danger" @click="handleDelete(scope.row)">删除</el-button>
              <el-button v-if="canOperate('position:view')" size="small" @click="handleView(scope.row)">查看</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="500px"
      @close="handleDialogClose"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="100px"
      >
        <el-form-item label="岗位名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入岗位名称" :disabled="dialogMode === 'view' || !canWrite" />
        </el-form-item>
        <el-form-item label="所属部门" prop="departmentId">
          <el-select v-model="formData.departmentId" placeholder="请选择所属部门" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
            <el-option
              v-for="dept in enabledDepartmentOptions"
              :key="dept.id"
              :label="formatDeptLabel(dept)"
              :value="dept.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="formData.status" :disabled="dialogMode === 'view' || !canWrite">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <template v-if="dialogMode === 'view'">
          <el-button type="primary" @click="dialogVisible = false">关闭</el-button>
        </template>
        <template v-else>
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit">确定</el-button>
        </template>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { getPositionList, savePosition, updatePosition, deletePosition } from '@/api/position'
import { getDepartmentList } from '@/api/department'
import { getEmployeeList } from '@/api/employee'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePermission } from '@/utils/permission'

const originalList = ref([])
const filteredList = ref([])
const departmentOptions = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增岗位')
const formRef = ref(null)
const isEdit = ref(false)
const dialogMode = ref('create')
const originalStatus = ref(1) // 记录编辑前的原始状态（用于禁用校验）
const quickToggleLoadingIds = ref(new Set()) // 快捷启停按钮防重复点击锁

// 使用权限工具
const { canWrite, canOperate } = usePermission()

const searchForm = reactive({
  name: '',
  departmentId: null,
  status: null
})

const formData = reactive({
  id: null,
  name: '',
  departmentId: 0,
  status: 1
})

const formRules = {
  name: [
    { required: true, message: '请输入岗位名称', trigger: 'blur' }
  ],
  departmentId: [
    {
      validator: (rule, value, callback) => {
        if (value === 0 || value === null || value === undefined) {
          callback(new Error('请选择所属部门'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
  ]
}

// 启用部门选项（仅显示启用部门，编辑时包含当前选中的部门）
const enabledDepartmentOptions = computed(() => {
  const enabled = (departmentOptions.value || []).filter(d => d.status === 1)
  
  // 编辑时，如果当前选中的部门是禁用的，也要包含进来（否则回显丢失）
  if (formData.departmentId && formData.departmentId !== 0) {
    const currentDept = departmentOptions.value.find(d => d.id === formData.departmentId)
    if (currentDept && currentDept.status === 0) {
      // 当前部门已禁用，但仍需显示
      const exists = enabled.find(d => d.id === currentDept.id)
      if (!exists) {
        enabled.push(currentDept)
      }
    }
  }
  
  return enabled
})

// 展示层工具函数：统一缺失值显示
const displayText = (val) => {
  if (val === null || val === undefined) return '-'
  const s = String(val).trim()
  return s ? s : '-'
}

const displayDateTime = (val) => {
  if (!val) return '-'
  const d = new Date(val)
  if (isNaN(d.getTime())) return '-'
  const yyyy = d.getFullYear()
  const mm = String(d.getMonth() + 1).padStart(2, '0')
  const dd = String(d.getDate()).padStart(2, '0')
  const hh = String(d.getHours()).padStart(2, '0')
  const mi = String(d.getMinutes()).padStart(2, '0')
  return `${yyyy}-${mm}-${dd} ${hh}:${mi}`
}

const statusView = (status) => {
  if (status === null || status === undefined) return { kind: 'empty', text: '-' }
  if (status === 1) return { kind: 'tag', type: 'success', text: '启用' }
  if (status === 0) return { kind: 'tag', type: 'danger', text: '禁用' }
  return { kind: 'tag', type: 'info', text: '未知' }
}

// 展示层 helper：避免模板中重复调用 statusView
const statusViewOf = (row) => statusView(row?.status)

// 细粒度 helper：避免模板中重复取 statusViewOf 的属性
const statusKindOf = (row) => statusViewOf(row).kind
const statusTextOf = (row) => statusViewOf(row).text
const statusTypeOf = (row) => statusViewOf(row).type

// 格式化部门标签（禁用部门标注）
const formatDeptLabel = (dept) => {
  return dept.status === 0 ? `${dept.name}（已禁用）` : dept.name
}

const loadData = async () => {
  try {
    const res = await getPositionList()
    if (res.code === 200) {
      originalList.value = res.data || []
      applyFilter()
    }
  } catch (error) {
    ElMessage.error('加载数据失败')
  }
}

const applyFilter = () => {
  let result = [...originalList.value]
  
  if (searchForm.name) {
    const kw = searchForm.name.trim()
    if (kw) {
      result = result.filter(item => {
        const n = String(item.name || '')
        return n.toLowerCase().includes(kw.toLowerCase())
      })
    }
  }
  
  if (searchForm.departmentId !== null && searchForm.departmentId !== undefined) {
    result = result.filter(item => item.departmentId === searchForm.departmentId)
  }
  
  if (searchForm.status !== null && searchForm.status !== undefined) {
    result = result.filter(item => item.status === searchForm.status)
  }
  
  filteredList.value = result
}

const handleSearch = () => {
  applyFilter()
}

const handleReset = () => {
  searchForm.name = ''
  searchForm.departmentId = null
  searchForm.status = null
  applyFilter()
}

const loadDepartments = async () => {
  try {
    const res = await getDepartmentList()
    if (res.code === 200) {
      departmentOptions.value = res.data || []
    }
  } catch (error) {
    ElMessage.error('加载部门失败')
  }
}

const getDeptName = (deptId) => {
  if (!deptId) return null
  const dept = departmentOptions.value.find(d => d.id === deptId)
  return dept ? dept.name : null
}

const formatDateTime = (val) => {
  if (!val) return '-'
  const date = new Date(val)
  if (isNaN(date.getTime())) return '-'
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}

/**
 * 检查岗位是否被员工引用（Header totalCount 优先，data fallback）
 * 返回：
 * - inUse: true 表示明确被引用（应阻止删除/禁用）
 * - inUse: false 表示明确未被引用或校验失败（校验失败也返回 false，以保持"失败不阻止"的既有行为）
 * - checked: 是否成功完成校验（失败时为 false，用于打印 warn/排查）
 */
const checkPositionInUse = async (positionId) => {
  if (!positionId) return { inUse: false, checked: false }

  try {
    const empRes = await getEmployeeList({ pageNum: 1, pageSize: 1, positionId })

    // 优先从 Header 读取 X-Total-Count
    const totalCount = empRes._headers?.['x-total-count'] || empRes._headers?.['X-Total-Count']
    const total = Number(totalCount || 0)

    if (total > 0) {
      return { inUse: true, checked: true }
    }

    // Fallback：若 headers 不存在或解析失败，使用 data.some 兜底
    if (!totalCount && empRes.code === 200 && empRes.data && Array.isArray(empRes.data)) {
      const hasEmployee = empRes.data.some(emp =>
        emp.positionId === positionId || emp.posId === positionId
      )
      if (hasEmployee) {
        return { inUse: true, checked: true }
      }
    }

    return { inUse: false, checked: true }
  } catch (error) {
    console.warn('检查岗位使用情况失败（不阻止）:', error)
    // 保持既有策略：检查失败不阻止
    return { inUse: false, checked: false }
  }
}

const handleAdd = () => {
  if (!canOperate('position:create')) {
    ElMessage.error('无权限操作')
    return
  }
  isEdit.value = false
  dialogMode.value = 'create'
  dialogTitle.value = '新增岗位'
  resetForm()
  originalStatus.value = 1 // 新增默认启用
  dialogVisible.value = true
}

const handleEdit = (row) => {
  if (!canOperate('position:edit')) {
    ElMessage.error('无权限操作')
    return
  }
  isEdit.value = true
  dialogMode.value = 'edit'
  dialogTitle.value = '编辑岗位'
  formData.id = row.id
  formData.name = row.name
  formData.departmentId = row.departmentId ?? 0
  formData.status = row.status
  originalStatus.value = row.status // 记录编辑前原始状态
  dialogVisible.value = true
}

const handleView = (row) => {
  dialogMode.value = 'view'
  dialogTitle.value = '查看岗位'
  formData.id = row.id
  formData.name = row.name
  formData.departmentId = row.departmentId ?? 0
  formData.status = row.status
  dialogVisible.value = true
}

// 快捷切换启用/禁用状态
const handleQuickToggleStatus = async (row) => {
  if (!canOperate('position:edit')) {
    ElMessage.error('无权限操作')
    return
  }
  
  // 防呆：row.id 不存在
  if (!row?.id) return
  
  // 防重复点击
  if (quickToggleLoadingIds.value.has(row.id)) return
  
  const nextStatus = row.status === 1 ? 0 : 1
  const actionText = nextStatus === 1 ? '启用' : '禁用'
  
  // 禁用时需要二次确认
  if (nextStatus === 0) {
    try {
      await ElMessageBox.confirm(`确定要禁用岗位"${row.name}"吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch (error) {
      if (error === 'cancel') return
    }
  }
  
  try {
    quickToggleLoadingIds.value.add(row.id)
    await updatePosition({
      id: row.id,
      name: row.name,
      departmentId: row.departmentId,
      status: nextStatus
    })
    ElMessage.success(`${actionText}成功`)
    loadData()
  } catch (error) {
    ElMessage.error(`${actionText}失败`)
  } finally {
    quickToggleLoadingIds.value.delete(row.id)
  }
}

const handleDelete = async (row) => {
  if (!canOperate('position:delete')) {
    ElMessage.error('无权限操作')
    return
  }
  
  // 前端软校验：检查岗位是否被员工引用（基于 Header totalCount 优先判定）
  const checkRes = await checkPositionInUse(row.id)
  if (checkRes.inUse) {
    ElMessage.warning('该岗位下存在员工，无法删除')
    return
  }
  
  try {
    await ElMessageBox.confirm('确定要删除该岗位吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deletePosition(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      const errorMsg = error?.message || error?.msg || '删除失败'
      ElMessage.error(errorMsg)
    }
  }
}

const handleSubmit = async () => {
  const opKey = isEdit.value ? 'position:edit' : 'position:create'
  if (!canOperate(opKey)) {
    ElMessage.error('无权限操作')
    return
  }
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      // P2-2 禁用校验：若从启用改为禁用，需检查员工引用
      if (isEdit.value && originalStatus.value === 1 && formData.status === 0) {
        const checkRes = await checkPositionInUse(formData.id)
        if (checkRes.inUse) {
          ElMessage.warning('该岗位下存在员工，无法禁用')
          return
        }
      }
      
      try {
        if (isEdit.value) {
          await updatePosition(formData)
          ElMessage.success('更新成功')
        } else {
          await savePosition(formData)
          ElMessage.success('新增成功')
        }
        dialogVisible.value = false
        loadData()
      } catch (error) {
        ElMessage.error(isEdit.value ? '更新失败' : '新增失败')
      }
    }
  })
}

const handleDialogClose = () => {
  resetForm()
  dialogMode.value = 'create'
  originalStatus.value = 1 // 重置原始状态
  formRef.value?.clearValidate()
}

const resetForm = () => {
  formData.id = null
  formData.name = ''
  formData.departmentId = 0
  formData.status = 1
  originalStatus.value = 1 // 重置原始状态
}

onMounted(() => {
  Promise.all([loadData(), loadDepartments()])
})
</script>

<style scoped>
.position-management {
  width: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.action-buttons {
  white-space: nowrap;
}
</style>
