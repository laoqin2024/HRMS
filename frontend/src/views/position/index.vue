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
            <el-input v-model="searchForm.name" placeholder="请输入岗位名称" clearable style="width: 200px;" />
          </el-form-item>
          <el-form-item label="部门">
            <el-select v-model="searchForm.departmentId" placeholder="全部" clearable style="width: 150px;">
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
            <el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 120px;">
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
      <el-table :data="filteredList" style="width: 100%">
        <el-table-column prop="name" label="岗位名称">
          <template #default="scope">
            {{ scope.row.name || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="所属部门" width="120">
          <template #default="scope">
            {{ getDeptName(scope.row.departmentId) || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 1" type="success">启用</el-tag>
            <el-tag v-else-if="scope.row.status === 0" type="danger">禁用</el-tag>
            <el-tag v-else-if="scope.row.status !== null && scope.row.status !== undefined" type="info">未知</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="scope">
            <el-button v-if="canOperate('position:edit')" size="small" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button v-if="canOperate('position:delete')" size="small" type="danger" @click="handleDelete(scope.row)">删除</el-button>
            <el-button v-if="canOperate('position:view')" size="small" @click="handleView(scope.row)">查看</el-button>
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
              v-for="dept in departmentOptions"
              :key="dept.id"
              :label="dept.name"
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
import { ref, reactive, onMounted } from 'vue'
import { getPositionList, savePosition, updatePosition, deletePosition } from '@/api/position'
import { getDepartmentList } from '@/api/department'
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
    result = result.filter(item => item.name && item.name.includes(searchForm.name))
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

const handleAdd = () => {
  if (!canOperate('position:create')) {
    ElMessage.error('无权限操作')
    return
  }
  isEdit.value = false
  dialogMode.value = 'create'
  dialogTitle.value = '新增岗位'
  resetForm()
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

const handleDelete = async (row) => {
  if (!canOperate('position:delete')) {
    ElMessage.error('无权限操作')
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
      ElMessage.error('删除失败')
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
  formRef.value?.clearValidate()
}

const resetForm = () => {
  formData.id = null
  formData.name = ''
  formData.departmentId = 0
  formData.status = 1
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
</style>
