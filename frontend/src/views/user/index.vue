<template>
  <div class="user-management">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>用户管理</span>
          <el-button 
            v-if="canOperate('user:create')" 
            type="primary" 
            @click="handleAdd"
          >
            新增用户
          </el-button>
        </div>
      </template>
      <div class="search-bar" style="margin-bottom: 16px;">
        <el-form :inline="true" :model="searchForm" class="demo-form-inline">
          <el-form-item label="用户名/姓名">
            <el-input v-model="searchForm.keyword" placeholder="用户名或真实姓名" clearable style="width: 200px;" />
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
        <el-table-column prop="username" label="用户名">
          <template #default="scope">
            {{ scope.row.username || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="realName" label="真实姓名">
          <template #default="scope">
            {{ scope.row.realName || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱">
          <template #default="scope">
            {{ scope.row.email || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号">
          <template #default="scope">
            {{ scope.row.phone || '-' }}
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
        <el-table-column prop="role" label="角色" width="100">
          <template #default="scope">
            {{ scope.row.role || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240">
          <template #default="scope">
            <el-button v-if="canOperate('user:edit')" size="small" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button v-if="canOperate('user:assignRole')" size="small" @click="handleAssignRole(scope.row)">授权</el-button>
            <el-button v-if="canOperate('user:delete')" size="small" type="danger" @click="handleDelete(scope.row)">删除</el-button>
            <el-button v-if="canOperate('user:view')" size="small" @click="handleView(scope.row)">查看</el-button>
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
        <el-form-item label="用户名" prop="username">
          <el-input v-model="formData.username" placeholder="请输入用户名" :disabled="dialogMode === 'view' || !canWrite" />
        </el-form-item>
        <el-form-item label="密码" prop="password" :required="!isEdit">
          <el-input v-model="formData.password" type="password" placeholder="请输入密码" :disabled="dialogMode === 'view' || !canWrite" />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="formData.realName" placeholder="请输入真实姓名" :disabled="dialogMode === 'view' || !canWrite" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="formData.email" placeholder="请输入邮箱" :disabled="dialogMode === 'view' || !canWrite" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="formData.phone" placeholder="请输入手机号" :disabled="dialogMode === 'view' || !canWrite" />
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

    <el-dialog
      v-model="roleDialogVisible"
      title="角色授权"
      width="400px"
      @close="handleRoleDialogClose"
    >
      <el-form
        ref="roleFormRef"
        :model="roleFormData"
        :rules="roleFormRules"
        label-width="100px"
      >
        <el-form-item label="用户">
          <span>{{ roleFormData.username }}</span>
        </el-form-item>
        <el-form-item label="角色" prop="roleCode">
          <el-select v-model="roleFormData.roleCode" placeholder="请选择角色" style="width: 100%;" :disabled="!canWrite">
            <el-option
              v-for="role in roleList"
              :key="role.code"
              :label="role.name"
              :value="role.code"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleRoleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getUserList, saveUser, updateUser, deleteUser, getUserRole, assignRole } from '@/api/user'
import { getRoleList } from '@/api/auth'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePermission } from '@/utils/permission'

const originalList = ref([])
const filteredList = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增用户')
const formRef = ref(null)
const isEdit = ref(false)
const dialogMode = ref('create')
const roleDialogVisible = ref(false)
const roleFormRef = ref(null)
const roleList = ref([])
const currentUserId = ref(null)

// 使用权限工具
const { canWrite, canOperate } = usePermission()

const searchForm = reactive({
  keyword: '',
  status: null
})

const formData = reactive({
  id: null,
  username: '',
  password: '',
  realName: '',
  email: '',
  phone: '',
  status: 1
})

const formRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    {
      validator: (rule, value, callback) => {
        if (!isEdit.value && (!value || value.trim() === '')) {
          callback(new Error('请输入密码'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

const roleFormData = reactive({
  userId: null,
  username: '',
  roleCode: ''
})

const roleFormRules = {
  roleCode: [
    { required: true, message: '请选择角色', trigger: 'change' }
  ]
}

const loadData = async () => {
  try {
    const res = await getUserList()
    if (res.code === 200) {
      const users = res.data || []
      // 为每个用户加载角色信息
      for (const user of users) {
        try {
          const roleRes = await getUserRole(user.id)
          if (roleRes.code === 200 && roleRes.data) {
            user.role = roleRes.data
          } else {
            user.role = null
          }
        } catch (error) {
          user.role = null
        }
      }
      originalList.value = users
      applyFilter()
    }
  } catch (error) {
    ElMessage.error('加载数据失败')
  }
}

const loadRoleList = async () => {
  try {
    const res = await getRoleList()
    if (res.code === 200) {
      roleList.value = res.data || []
    }
  } catch (error) {
    ElMessage.error('加载角色列表失败')
  }
}

const applyFilter = () => {
  let result = [...originalList.value]
  
  if (searchForm.keyword) {
    const keyword = searchForm.keyword.toLowerCase()
    result = result.filter(item => 
      (item.username && item.username.toLowerCase().includes(keyword)) ||
      (item.realName && item.realName.toLowerCase().includes(keyword))
    )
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
  searchForm.keyword = ''
  searchForm.status = null
  applyFilter()
}

const handleAdd = () => {
  if (!canOperate('user:create')) {
    ElMessage.error('无权限操作')
    return
  }
  isEdit.value = false
  dialogMode.value = 'create'
  dialogTitle.value = '新增用户'
  resetForm()
  dialogVisible.value = true
}

const handleEdit = (row) => {
  if (!canOperate('user:edit')) {
    ElMessage.error('无权限操作')
    return
  }
  isEdit.value = true
  dialogMode.value = 'edit'
  dialogTitle.value = '编辑用户'
  formData.id = row.id
  formData.username = row.username || ''
  formData.password = ''
  formData.realName = row.realName || ''
  formData.email = row.email || ''
  formData.phone = row.phone || ''
  formData.status = row.status
  dialogVisible.value = true
}

const handleView = (row) => {
  dialogMode.value = 'view'
  dialogTitle.value = '查看用户'
  formData.id = row.id
  formData.username = row.username || ''
  formData.password = ''
  formData.realName = row.realName || ''
  formData.email = row.email || ''
  formData.phone = row.phone || ''
  formData.status = row.status
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  if (!canOperate('user:delete')) {
    ElMessage.error('无权限操作')
    return
  }
  try {
    await ElMessageBox.confirm('确定要删除该用户吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteUser(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleSubmit = async () => {
  const opKey = isEdit.value ? 'user:edit' : 'user:create'
  if (!canOperate(opKey)) {
    ElMessage.error('无权限操作')
    return
  }
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const submitData = { ...formData }
        if (isEdit.value && !submitData.password) {
          delete submitData.password
        }
        if (isEdit.value) {
          await updateUser(submitData)
          ElMessage.success('更新成功')
        } else {
          await saveUser(submitData)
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
  formData.username = ''
  formData.password = ''
  formData.realName = ''
  formData.email = ''
  formData.phone = ''
  formData.status = 1
}

const handleAssignRole = async (row) => {
  if (!canOperate('user:assignRole')) {
    ElMessage.error('无权限操作')
    return
  }
  currentUserId.value = row.id
  roleFormData.userId = row.id
  roleFormData.username = row.username || row.realName || '-'
  
  // 加载当前用户角色
  try {
    const res = await getUserRole(row.id)
    if (res.code === 200 && res.data) {
      roleFormData.roleCode = res.data
    } else {
      roleFormData.roleCode = ''
    }
  } catch (error) {
    roleFormData.roleCode = ''
  }
  
  roleDialogVisible.value = true
}

const handleRoleSubmit = async () => {
  if (!canOperate('user:assignRole')) {
    ElMessage.error('无权限操作')
    return
  }
  if (!roleFormRef.value) return
  await roleFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        await assignRole(currentUserId.value, roleFormData.roleCode)
        ElMessage.success('授权成功')
        roleDialogVisible.value = false
        // 刷新用户列表以更新角色显示
        loadData()
      } catch (error) {
        ElMessage.error('授权失败')
      }
    }
  })
}

const handleRoleDialogClose = () => {
  roleFormData.userId = null
  roleFormData.username = ''
  roleFormData.roleCode = ''
  roleFormRef.value?.clearValidate()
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

onMounted(() => {
  loadData()
  loadRoleList()
})
</script>

<style scoped>
.user-management {
  width: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
