<template>
  <div class="employee-management">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>员工管理</span>
          <el-button 
            v-if="canOperate('employee:create')" 
            type="primary" 
            @click="handleAdd"
          >
            新增员工
          </el-button>
        </div>
      </template>
      <div class="search-bar" style="margin-bottom: 16px;">
        <el-form :inline="true" :model="searchForm" class="demo-form-inline">
          <el-form-item label="姓名/编号">
            <el-input v-model="searchForm.keyword" placeholder="姓名或员工编号" clearable style="width: 200px;" />
          </el-form-item>
          <el-form-item label="部门">
            <el-select v-model="searchForm.deptId" placeholder="全部" clearable style="width: 150px;" @change="handleDeptChange">
              <el-option label="全部" :value="null" />
              <el-option
                v-for="dept in departmentOptions"
                :key="dept.id"
                :label="dept.name"
                :value="dept.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="岗位">
            <el-select v-model="searchForm.positionId" placeholder="全部" clearable style="width: 150px;" @change="handlePositionChange">
              <el-option label="全部" :value="null" />
              <el-option
                v-for="pos in filteredSearchPositionOptions"
                :key="pos.id"
                :label="pos.name"
                :value="pos.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 120px;" @change="handleStatusChange">
              <el-option
                v-for="item in statusOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="用工类型">
            <el-select v-model="searchForm.employmentType" placeholder="全部" clearable style="width: 120px;" @change="handleEmploymentTypeChange">
              <el-option
                v-for="item in employmentTypeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">搜索</el-button>
            <el-button @click="handleReset">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <!-- 排序提示 -->
      <div style="margin-bottom: 8px; font-size: 12px; color: #f56c6c; font-weight: bold;">
        排序说明：点击表头可切换 升序 → 降序 → 取消
      </div>
      <el-table :data="filteredList" style="width: 100%" @sort-change="handleSortChange" border stripe table-layout="fixed">
        <el-table-column prop="employeeNo" label="员工编号" width="120" sortable="custom" show-overflow-tooltip>
          <template #default="scope">
            {{ scope.row.employeeNo || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="name" label="姓名" width="100" sortable="custom" show-overflow-tooltip>
          <template #default="scope">
            {{ scope.row.name || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="性别" width="90">
          <template #default="scope">
            {{ scope.row.genderName || labelOf(genderOptions, scope.row.gender) }}
          </template>
        </el-table-column>
        <el-table-column prop="age" label="年龄" width="90" sortable="custom">
          <template #default="scope">
            {{ scope.row.age ?? '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="deptId" label="部门" width="180" sortable="custom" show-overflow-tooltip>
          <template #default="scope">
            {{ getDeptName(scope.row.departmentId || scope.row.deptId) || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="positionId" label="岗位" width="180" sortable="custom" show-overflow-tooltip>
          <template #default="scope">
            {{ getPositionName(scope.row.positionId) || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="户籍省/市" min-width="100" show-overflow-tooltip>
          <template #default="scope">
            {{ [scope.row.hukouProvince, scope.row.hukouCity].filter(Boolean).join(' / ') || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="120" show-overflow-tooltip>
          <template #default="scope">
            {{ scope.row.phone || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="scope">
            {{ scope.row.statusName || labelOf(statusOptions, scope.row.status) }}
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="160" sortable="custom" show-overflow-tooltip>
          <template #default="scope">
            {{ formatDateTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="scope">
            <div class="op-actions">
              <!-- 主操作：始终一行显示 -->
              <el-button
                v-if="canOperate('employee:edit')"
                size="small"
                type="primary"
                plain
                @click="handleEdit(scope.row)"
              >
                编辑
              </el-button>

              <el-button
                v-if="canOperate('employee:view')"
                size="small"
                plain
                @click="handleView(scope.row)"
              >
                查看
              </el-button>

              <!-- 次要操作：收纳到更多 -->
              <el-dropdown
                v-if="canOperate('employee:edit') || canOperate('employee:delete')"
                trigger="click"
                placement="bottom-end"
              >
                <el-button size="small" class="op-more" plain>
                  更多
                </el-button>

                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item
                      v-if="canOperate('employee:edit')"
                      @click="handleEmployeeEvent(scope.row)"
                    >
                      异动
                    </el-dropdown-item>

                    <el-dropdown-item
                      v-if="canOperate('employee:delete')"
                      divided
                      class="danger-item"
                      @click="handleDelete(scope.row)"
                    >
                      删除
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 分页组件 -->
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 16px; justify-content: flex-end;"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
      />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="800px"
      @close="handleDialogClose"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
      >
        <el-tabs v-model="activeTab">
          <el-tab-pane label="基本信息" name="basic">
            <el-form-item v-if="shouldShowField('employeeNo')" label="员工编号" prop="employeeNo">
              <el-input v-model="formData.employeeNo" placeholder="请输入员工编号" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('name')" label="姓名" prop="name">
              <el-input v-model="formData.name" placeholder="请输入姓名" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('idCardNo')" label="身份证号" prop="idCardNo">
              <el-input 
                v-model="formData.idCardNo" 
                placeholder="请输入身份证号" 
                :disabled="dialogMode === 'view' || !canWrite"
                @blur="parseIdCard"
              />
            </el-form-item>
            <el-form-item v-if="shouldShowField('gender')" label="性别" prop="gender">
              <el-select v-model="formData.gender" placeholder="请选择性别" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
                <el-option v-for="item in genderOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="shouldShowField('birthDate')" label="生日" prop="birthDate">
              <el-date-picker v-model="formData.birthDate" type="date" placeholder="请选择生日" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item label="年龄">
              <el-input :value="displayAge" placeholder="-" disabled />
            </el-form-item>
            <el-form-item v-if="shouldShowField('phone')" label="手机" prop="phone">
              <el-input v-model="formData.phone" placeholder="请输入手机号" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('maritalStatus')" label="婚姻状况">
              <el-select v-model="formData.maritalStatus" placeholder="请选择婚姻状况" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
                <el-option v-for="item in maritalStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-tab-pane>

          <el-tab-pane label="工作信息" name="work">
            <el-form-item v-if="shouldShowField('departmentId')" label="部门" prop="departmentId">
              <el-select v-model="formData.departmentId" placeholder="请选择部门" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
                <el-option v-for="dept in departmentOptions" :key="dept.id" :label="dept.name" :value="dept.id" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="shouldShowField('positionId')" label="岗位" prop="positionId">
              <el-select v-model="formData.positionId" placeholder="请选择岗位" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
                <el-option v-for="pos in filteredPositionOptions" :key="pos.id" :label="pos.name" :value="pos.id" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="shouldShowField('supervisorId')" label="直属上级" prop="supervisorId">
              <el-select v-model="formData.supervisorId" placeholder="请选择直属上级" filterable style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
                <el-option v-for="emp in originalList" :key="emp.id" :label="`${emp.name || '-'} (${emp.employeeNo || '-'})`" :value="emp.id" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="shouldShowField('hireDate')" label="入职日期" prop="hireDate">
              <el-date-picker v-model="formData.hireDate" type="date" placeholder="请选择入职日期" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('employmentType')" label="用工类型" prop="employmentType">
              <el-select v-model="formData.employmentType" placeholder="请选择用工类型" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
                <el-option v-for="item in employmentTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="shouldShowField('status')" label="员工状态" prop="status">
              <el-select v-model="formData.status" placeholder="请选择状态" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
                <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="shouldShowField('resignDate') && showResignDate" label="离职日期" prop="resignDate">
              <el-date-picker v-model="formData.resignDate" type="date" placeholder="请选择离职日期" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('workLocation')" label="工作地点">
              <el-input v-model="formData.workLocation" placeholder="请输入工作地点" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
          </el-tab-pane>

          <el-tab-pane label="住址与联系信息" name="contactAddress">
            <el-form-item v-if="shouldShowField('email')" label="邮箱" prop="email">
              <el-input v-model="formData.email" placeholder="请输入邮箱" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('address')" label="现住地址">
              <el-input v-model="formData.address" placeholder="请输入现住地址" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('mailingAddress')" label="邮寄地址">
              <el-input v-model="formData.mailingAddress" placeholder="请输入邮寄地址" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('emergencyContactName')" label="紧急联系人">
              <el-input v-model="formData.emergencyContactName" placeholder="请输入紧急联系人姓名" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('emergencyContactPhone')" label="紧急联系电话">
              <el-input v-model="formData.emergencyContactPhone" placeholder="请输入紧急联系人电话" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('emergencyContactAddress')" label="紧急联系人地址">
              <el-input v-model="formData.emergencyContactAddress" placeholder="请输入紧急联系人地址" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('hukouAddress')" label="户籍省/市/区">
              <el-cascader
                v-model="formData.hukouAddress"
                :options="regionOptions"
                placeholder="请选择省/市/区"
                clearable
                style="width: 100%"
                :disabled="dialogMode === 'view' || !canWrite"
                :props="{ checkStrictly: false }"
              />
            </el-form-item>
            <el-form-item v-if="shouldShowField('hukouAddressDetail')" label="户籍详细地址">
              <el-input v-model="formData.hukouAddressDetail" placeholder="请输入户籍详细地址" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('hukouPostalCode')" label="户籍邮政编码" prop="hukouPostalCode">
              <el-input v-model="formData.hukouPostalCode" placeholder="请输入6位邮编" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('residenceAddress')" label="现居省/市/区">
              <el-cascader
                v-model="formData.residenceAddress"
                :options="regionOptions"
                placeholder="请选择省/市/区"
                clearable
                style="width: 100%"
                :disabled="dialogMode === 'view' || !canWrite"
                :props="{ checkStrictly: false }"
              />
            </el-form-item>
            <el-form-item v-if="shouldShowField('residenceAddressDetail')" label="现居详细地址">
              <el-input v-model="formData.residenceAddressDetail" placeholder="请输入现居住详细地址" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('residencePostalCode')" label="现居邮政编码" prop="residencePostalCode">
              <el-input v-model="formData.residencePostalCode" placeholder="请输入6位邮编" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
          </el-tab-pane>

          <el-tab-pane label="学历信息" name="educationInfo">
            <el-form-item v-if="shouldShowField('education')" label="学历">
              <el-select v-model="formData.education" placeholder="请选择学历" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite">
                <el-option v-for="item in educationOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="shouldShowField('graduationSchool')" label="毕业院校">
              <el-input v-model="formData.graduationSchool" placeholder="请输入毕业院校" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('graduationDate')" label="毕业时间">
              <el-date-picker v-model="formData.graduationDate" type="date" placeholder="请选择毕业时间" style="width: 100%" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('major')" label="专业">
              <el-input v-model="formData.major" placeholder="请输入专业" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
            <el-form-item v-if="shouldShowField('remark')" label="备注">
              <el-input v-model="formData.remark" type="textarea" rows="3" placeholder="请输入备注" :disabled="dialogMode === 'view' || !canWrite" />
            </el-form-item>
          </el-tab-pane>
        </el-tabs>
      </el-form>
      <template #footer>
        <template v-if="dialogMode === 'view'">
          <el-button type="primary" @click="dialogVisible = false">关闭</el-button>
        </template>
        <template v-else>
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
        </template>
      </template>
    </el-dialog>

    <!-- 员工异动弹窗 -->
    <el-dialog
      v-model="eventDialogVisible"
      title="员工异动"
      width="600px"
      @close="handleEventDialogClose"
    >
      <el-form
        ref="eventFormRef"
        :model="eventFormData"
        :rules="eventFormRules"
        label-width="120px"
      >
        <el-form-item label="员工信息">
          <span>{{ currentEmployee?.name }} ({{ currentEmployee?.employeeNo }})</span>
        </el-form-item>
        <el-form-item label="异动类型" prop="eventType">
          <el-select v-model="eventFormData.eventType" placeholder="请选择异动类型" style="width: 100%">
            <el-option label="入职" :value="1" />
            <el-option label="调岗" :value="2" />
            <el-option label="离职" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="生效日期" prop="effectiveDate">
          <el-date-picker v-model="eventFormData.effectiveDate" type="date" placeholder="请选择生效日期" style="width: 100%" />
        </el-form-item>
        
        <!-- 调岗时显示 -->
        <template v-if="eventFormData.eventType === 2">
          <el-form-item label="调入部门" prop="afterDepartmentId">
            <el-select v-model="eventFormData.afterDepartmentId" placeholder="请选择部门" style="width: 100%">
              <el-option v-for="dept in departmentOptions" :key="dept.id" :label="dept.name" :value="dept.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="调入岗位" prop="afterPositionId">
            <el-select v-model="eventFormData.afterPositionId" placeholder="请选择岗位" style="width: 100%">
              <el-option v-for="pos in positionOptions" :key="pos.id" :label="pos.name" :value="pos.id" />
            </el-select>
          </el-form-item>
        </template>
        
        <!-- 入职时显示 -->
        <template v-if="eventFormData.eventType === 1">
          <el-form-item label="入职部门" prop="afterDepartmentId">
            <el-select v-model="eventFormData.afterDepartmentId" placeholder="请选择部门" style="width: 100%">
              <el-option v-for="dept in departmentOptions" :key="dept.id" :label="dept.name" :value="dept.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="入职岗位" prop="afterPositionId">
            <el-select v-model="eventFormData.afterPositionId" placeholder="请选择岗位" style="width: 100%">
              <el-option v-for="pos in positionOptions" :key="pos.id" :label="pos.name" :value="pos.id" />
            </el-select>
          </el-form-item>
        </template>
        
        <!-- 离职时显示 -->
        <template v-if="eventFormData.eventType === 3">
          <el-form-item label="离职日期" prop="afterResignDate">
            <el-date-picker v-model="eventFormData.afterResignDate" type="date" placeholder="请选择离职日期" style="width: 100%" />
          </el-form-item>
        </template>
        
        <el-form-item label="异动原因" prop="reason">
          <el-input v-model="eventFormData.reason" placeholder="请输入异动原因" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="eventFormData.remark" type="textarea" rows="3" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="eventDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleEventSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch, nextTick } from 'vue'
import { getEmployeeList, saveEmployee, updateEmployee, deleteEmployee } from '@/api/employee'
import { getDepartmentList } from '@/api/department'
import { getPositionList } from '@/api/position'
import { createEmployeeEvent } from '@/api/employeeEvent'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePermission } from '@/utils/permission'
import { 
  GENDER_OPTIONS, 
  EMPLOYMENT_TYPE_OPTIONS, 
  EMPLOYEE_STATUS_OPTIONS,
  EDUCATION_OPTIONS,
  MARITAL_STATUS_OPTIONS,
  labelOf 
} from '@/constants/employeeEnums'

const originalList = ref([])
const filteredList = ref([])
const departmentOptions = ref([])
const positionOptions = ref([])
const submitLoading = ref(false)

// 分页状态
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 排序状态
const sortField = ref(null)
const sortOrder = ref(null)

// 请求序号（防止响应乱序覆盖）
let loadSeq = 0

// 使用统一枚举常量
const genderOptions = GENDER_OPTIONS
const employmentTypeOptions = EMPLOYMENT_TYPE_OPTIONS
const statusOptions = EMPLOYEE_STATUS_OPTIONS
const educationOptions = EDUCATION_OPTIONS
const maritalStatusOptions = MARITAL_STATUS_OPTIONS

// 简易省市区选项（可替换为真实数据源）
const regionOptions = ref([
  {
    value: '北京市',
    label: '北京市',
    children: [
      {
        value: '北京市',
        label: '北京市',
        children: [
          { value: '东城区', label: '东城区' },
          { value: '西城区', label: '西城区' },
          { value: '朝阳区', label: '朝阳区' },
          { value: '海淀区', label: '海淀区' }
        ]
      }
    ]
  },
  {
    value: '上海市',
    label: '上海市',
    children: [
      {
        value: '上海市',
        label: '上海市',
        children: [
          { value: '黄浦区', label: '黄浦区' },
          { value: '徐汇区', label: '徐汇区' },
          { value: '浦东新区', label: '浦东新区' }
        ]
      }
    ]
  }
])

const dialogVisible = ref(false)
const dialogTitle = ref('新增员工')
const formRef = ref(null)
const isEdit = ref(false)
// 弹窗模式：'create' | 'edit' | 'view'
const dialogMode = ref('create')
const activeTab = ref('basic')

// 使用权限工具
const { canWrite, canViewField, canOperate } = usePermission()

// 字段可见性判断（用于查看模式下的字段级权限）
const shouldShowField = (fieldKey) => {
  if (dialogMode.value !== 'view') return true
  if (canWrite.value) return true
  return canViewField(fieldKey)
}

const searchForm = reactive({
  keyword: '',
  deptId: null,
  positionId: null,
  status: null,
  employmentType: null
})

const formData = reactive({
  id: null,
  employeeNo: '',
  name: '',
  gender: null,
  idCardNo: '',
  birthDate: '',
  departmentId: null,
  positionId: null,
  supervisorId: null,
  hireDate: '',
  employmentType: null,
  status: null,
  resignDate: '',
  phone: '',
  email: '',
  address: '',
  mailingAddress: '',
  hukouAddress: [],
  hukouAddressDetail: '',
  hukouPostalCode: '',
  residenceAddress: [],
  residenceAddressDetail: '',
  residencePostalCode: '',
  emergencyContactName: '',
  emergencyContactPhone: '',
  emergencyContactAddress: '',
  workLocation: '',
  education: null,
  graduationSchool: '',
  graduationDate: '',
  major: '',
  maritalStatus: null,
  remark: ''
})

const formRules = {
  employeeNo: [{ required: true, message: '请输入员工编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  departmentId: [{ required: true, message: '请选择部门', trigger: 'change' }],
  positionId: [{ required: true, message: '请选择岗位', trigger: 'change' }],
  hireDate: [{ required: true, message: '请选择入职日期', trigger: 'change' }],
  employmentType: [{ required: true, message: '请选择用工类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择员工状态', trigger: 'change' }],
  phone: [
    {
      validator: (rule, value, callback) => {
        if (!value) return callback()
        const ok = /^1[3-9]\d{9}$/.test(value)
        return ok ? callback() : callback(new Error('请输入合法手机号'))
      },
      trigger: 'blur'
    }
  ],
  email: [
    {
      validator: (rule, value, callback) => {
        if (!value) return callback()
        const ok = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(value)
        return ok ? callback() : callback(new Error('请输入合法邮箱'))
      },
      trigger: 'blur'
    }
  ],
  hukouPostalCode: [
    {
      validator: (rule, value, callback) => {
        if (!value) return callback()
        const ok = /^\d{6}$/.test(value)
        return ok ? callback() : callback(new Error('邮编需为6位数字'))
      },
      trigger: 'blur'
    }
  ],
  residencePostalCode: [
    {
      validator: (rule, value, callback) => {
        if (!value) return callback()
        const ok = /^\d{6}$/.test(value)
        return ok ? callback() : callback(new Error('邮编需为6位数字'))
      },
      trigger: 'blur'
    }
  ]
}

const loadData = async () => {
  try {
    // 构建服务端筛选参数
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    
    // 仅在非空时传递筛选参数
    const keyword = searchForm.keyword?.trim()
    if (keyword) params.name = keyword
    if (searchForm.deptId !== null && searchForm.deptId !== undefined && searchForm.deptId !== '') params.deptId = searchForm.deptId
    if (searchForm.positionId !== null && searchForm.positionId !== undefined && searchForm.positionId !== '') params.positionId = searchForm.positionId
    if (searchForm.status) params.status = searchForm.status
    if (searchForm.employmentType !== null && searchForm.employmentType !== undefined && searchForm.employmentType !== '') params.employmentType = searchForm.employmentType
    
    // 排序参数
    if (sortField.value) params.sortField = sortField.value
    if (sortOrder.value) params.sortOrder = sortOrder.value
    
    // 递增请求序号
    const currentSeq = ++loadSeq
    
    const res = await getEmployeeList(params)
    
    // 校验响应序号，过期响应直接丢弃
    if (currentSeq !== loadSeq) return
    
    if (res.code === 200) {
      // 服务端已过滤，直接使用返回数据
      originalList.value = res.data || []
      filteredList.value = res.data || []
      
      // 从响应头读取分页信息
      if (res._headers) {
        const totalCount = res._headers['x-total-count'] || res._headers['X-Total-Count']
        total.value = Number(totalCount || 0)
      }
    }
  } catch (error) {
    ElMessage.error('加载数据失败')
  }
}

const applyFilter = () => {
  let result = [...originalList.value]
  if (searchForm.keyword) {
    const keyword = searchForm.keyword.toLowerCase()
    result = result.filter(item =>
      (item.name && item.name.toLowerCase().includes(keyword)) ||
      (item.employeeNo && item.employeeNo.toLowerCase().includes(keyword))
    )
  }
  if (searchForm.deptId !== null && searchForm.deptId !== undefined) {
    result = result.filter(item => (item.deptId || item.departmentId) === searchForm.deptId)
  }
  if (searchForm.positionId !== null && searchForm.positionId !== undefined) {
    result = result.filter(item => (item.positionId) === searchForm.positionId)
  }
  if (searchForm.status) {
    result = result.filter(item => item.status && `${item.status}`.includes(searchForm.status))
  }
  filteredList.value = result
}

const handleSearch = () => {
  pageNum.value = 1
  loadData()
}

// 筛选项变更：统一触发服务端查询
const handleDeptChange = () => {
  // 部门变更后岗位候选会变化，清空已选岗位避免无效组合
  searchForm.positionId = null
  pageNum.value = 1
  loadData()
}

const handlePositionChange = () => {
  pageNum.value = 1
  loadData()
}

const handleStatusChange = () => {
  pageNum.value = 1
  loadData()
}

const handleEmploymentTypeChange = () => {
  pageNum.value = 1
  loadData()
}

const handleSortChange = ({ prop, order }) => {
  if (order === 'ascending') {
    sortField.value = prop
    sortOrder.value = 'asc'
  } else if (order === 'descending') {
    sortField.value = prop
    sortOrder.value = 'desc'
  } else {
    sortField.value = null
    sortOrder.value = null
  }
  pageNum.value = 1
  loadData()
}

const handleReset = () => {
  searchForm.keyword = ''
  searchForm.deptId = null
  searchForm.positionId = null
  searchForm.status = null
  searchForm.employmentType = null
  pageNum.value = 1
  loadData()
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

const loadPositions = async () => {
  try {
    const res = await getPositionList()
    if (res.code === 200) {
      positionOptions.value = res.data || []
    }
  } catch (error) {
    ElMessage.error('加载岗位失败')
  }
}

const getDeptName = (deptId) => {
  const idVal = deptId || deptId === 0 ? deptId : null
  if (idVal === null) return null
  const dept = departmentOptions.value.find(d => d.id === idVal)
  return dept ? dept.name : null
}

const getPositionName = (positionId) => {
  if (!positionId && positionId !== 0) return null
  const pos = positionOptions.value.find(p => p.id === positionId)
  return pos ? pos.name : null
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

const formatRegion = (province, city, district) => {
  const parts = [province, city, district].filter(Boolean)
  return parts.length ? parts.join(' / ') : '-'
}

const showResignDate = computed(() => Number(formData.status) === 4)

const formatEnum = (value, options) => {
  const found = options.find(item => item.value === value)
  return found ? found.label : (value ?? '-')
}

const toNumberOrNull = (val) => {
  if (val === undefined || val === null || val === '') return null
  const num = Number(val)
  return Number.isNaN(num) ? null : num
}

const filteredPositionOptions = computed(() => {
  if (!formData.departmentId) return positionOptions.value
  return positionOptions.value.filter(pos => pos.departmentId === formData.departmentId || pos.deptId === formData.departmentId)
})

const filteredSearchPositionOptions = computed(() => {
  if (!searchForm.deptId) return positionOptions.value
  return positionOptions.value.filter(pos => pos.departmentId === searchForm.deptId || pos.deptId === searchForm.deptId)
})

const buildRegionArray = (province, city, district) => {
  const parts = [province, city, district].filter(Boolean)
  return parts.length ? parts : []
}

// 日期格式化工具函数：统一输出 'YYYY-MM-DD' 格式
const toDateString = (v) => {
  if (!v) return null
  const d = (v instanceof Date) ? v : new Date(v)
  if (Number.isNaN(d.getTime())) return null
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

// 字段 → Tab 映射表（用于校验失败时自动跳转）
const fieldTabMap = {
  employeeNo: 'basic',
  name: 'basic',
  gender: 'basic',
  idCardNo: 'basic',
  birthDate: 'basic',
  phone: 'basic',
  maritalStatus: 'basic',
  departmentId: 'work',
  positionId: 'work',
  supervisorId: 'work',
  hireDate: 'work',
  employmentType: 'work',
  status: 'work',
  resignDate: 'work',
  workLocation: 'work',
  email: 'contactAddress',
  address: 'contactAddress',
  mailingAddress: 'contactAddress',
  emergencyContactName: 'contactAddress',
  emergencyContactPhone: 'contactAddress',
  emergencyContactAddress: 'contactAddress',
  hukouAddress: 'contactAddress',
  hukouAddressDetail: 'contactAddress',
  hukouPostalCode: 'contactAddress',
  residenceAddress: 'contactAddress',
  residenceAddressDetail: 'contactAddress',
  residencePostalCode: 'contactAddress',
  education: 'educationInfo',
  graduationSchool: 'educationInfo',
  graduationDate: 'educationInfo',
  major: 'educationInfo',
  remark: 'educationInfo'
}

// 计算年龄（仅用于展示，不提交后端）
const displayAge = computed(() => {
  if (!formData.birthDate) return '-'
  
  const birthDate = new Date(formData.birthDate)
  if (isNaN(birthDate.getTime())) return '-'
  
  const today = new Date()
  let age = today.getFullYear() - birthDate.getFullYear()
  const monthDiff = today.getMonth() - birthDate.getMonth()
  
  if (monthDiff < 0 || (monthDiff === 0 && today.getDate() < birthDate.getDate())) {
    age--
  }
  
  return age >= 0 ? age : '-'
})

// 身份证号解析函数
const parseIdCard = () => {
  const idCard = formData.idCardNo?.trim()
  if (!idCard) return
  
  // 18位身份证号
  if (idCard.length === 18) {
    // 提取出生日期：第7-14位 YYYYMMDD
    const year = parseInt(idCard.substring(6, 10))
    const month = parseInt(idCard.substring(10, 12))
    const day = parseInt(idCard.substring(12, 14))
    
    // 验证日期有效性
    if (year >= 1900 && year <= new Date().getFullYear() && month >= 1 && month <= 12 && day >= 1 && day <= 31) {
      const dateStr = `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`
      formData.birthDate = dateStr
    }
    
    // 提取性别：第17位（倒数第二位），奇数为男，偶数为女
    const genderCode = parseInt(idCard.substring(16, 17))
    if (!isNaN(genderCode)) {
      formData.gender = genderCode % 2 === 1 ? 1 : 2 // 1-男，2-女
    }
  }
  // 15位身份证号（旧版）
  else if (idCard.length === 15) {
    // 提取出生日期：第7-12位 YYMMDD
    const year = 1900 + parseInt(idCard.substring(6, 8))
    const month = parseInt(idCard.substring(8, 10))
    const day = parseInt(idCard.substring(10, 12))
    
    if (year >= 1900 && year <= new Date().getFullYear() && month >= 1 && month <= 12 && day >= 1 && day <= 31) {
      const dateStr = `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`
      formData.birthDate = dateStr
    }
    
    // 提取性别：第15位（最后一位），奇数为男，偶数为女
    const genderCode = parseInt(idCard.substring(14, 15))
    if (!isNaN(genderCode)) {
      formData.gender = genderCode % 2 === 1 ? 1 : 2
    }
  }
}

const buildPayload = () => {
  const [hukouProvince = '', hukouCity = '', hukouDistrict = ''] = formData.hukouAddress || []
  const [residenceProvince = '', residenceCity = '', residenceDistrict = ''] = formData.residenceAddress || []
  
  // 辅助函数：将空字符串转为 null，避免提交 NaN
  const toNumberOrNull = (value) => {
    if (value === null || value === undefined || value === '') return null
    const num = Number(value)
    return isNaN(num) ? null : num
  }
  
  const payload = {
    id: formData.id,
    employeeNo: formData.employeeNo,
    name: formData.name,
    gender: toNumberOrNull(formData.gender), // 强制 Number，空字符串转 null
    idCard: formData.idCardNo, // 映射到后端字段 id_card
    birthDate: toDateString(formData.birthDate), // 统一日期格式
    phone: formData.phone,
    email: formData.email,
    address: formData.address,
    mailingAddress: formData.mailingAddress,
    emergencyContactName: formData.emergencyContactName,
    emergencyContactPhone: formData.emergencyContactPhone,
    emergencyContactAddress: formData.emergencyContactAddress,
    hukouProvince,
    hukouCity,
    hukouDistrict,
    hukouAddressDetail: formData.hukouAddressDetail,
    hukouPostalCode: formData.hukouPostalCode,
    residenceProvince,
    residenceCity,
    residenceDistrict,
    residenceAddressDetail: formData.residenceAddressDetail,
    residencePostalCode: formData.residencePostalCode,
    deptId: formData.departmentId, // 后端只接收 deptId
    positionId: formData.positionId,
    supervisorId: formData.supervisorId,
    hireDate: toDateString(formData.hireDate), // 统一日期格式
    employmentType: toNumberOrNull(formData.employmentType), // 强制 Number，空字符串转 null
    status: toNumberOrNull(formData.status), // 强制 Number，空字符串转 null
    resignDate: toDateString(formData.resignDate), // 统一日期格式，空值返回 null
    workLocation: formData.workLocation,
    education: toNumberOrNull(formData.education),
    maritalStatus: toNumberOrNull(formData.maritalStatus),
    graduationSchool: formData.graduationSchool,
    graduationDate: toDateString(formData.graduationDate), // 统一日期格式
    major: formData.major,
    remark: formData.remark
  }
  
  // 开发环境诊断日志
  if (process.env.NODE_ENV === 'development') {
    console.log('[employee save payload]', payload)
  }
  
  return payload
}

const handleAdd = () => {
  if (!canOperate('employee:create')) {
    ElMessage.error('无权限操作')
    return
  }
  isEdit.value = false
  dialogMode.value = 'create'
  dialogTitle.value = '新增员工'
  resetForm()
  dialogVisible.value = true
}

const fillForm = (row) => {
  formData.id = row.id || null
  formData.employeeNo = row.employeeNo || ''
  formData.name = row.name || ''
  formData.gender = toNumberOrNull(row.gender)
  formData.idCardNo = row.idCardNo || row.idCard || ''
  formData.birthDate = row.birthDate || ''
  // 前端使用 departmentId（与后端 VO 字段名一致）
  formData.departmentId = row.departmentId ?? row.deptId ?? null
  formData.positionId = row.positionId ?? null
  formData.supervisorId = row.supervisorId ?? null
  formData.hireDate = row.hireDate || ''
  formData.employmentType = toNumberOrNull(row.employmentType) // 强制 Number
  formData.status = toNumberOrNull(row.status) // 强制 Number
  formData.resignDate = row.resignDate || ''
  formData.phone = row.phone || ''
  formData.email = row.email || ''
  formData.address = row.address || ''
  formData.mailingAddress = row.mailingAddress || ''
  formData.emergencyContactName = row.emergencyContactName || ''
  formData.emergencyContactPhone = row.emergencyContactPhone || ''
  formData.emergencyContactAddress = row.emergencyContactAddress || ''
  formData.hukouAddress = buildRegionArray(row.hukouProvince, row.hukouCity, row.hukouDistrict)
  formData.hukouAddressDetail = row.hukouAddressDetail || ''
  formData.hukouPostalCode = row.hukouPostalCode || ''
  formData.residenceAddress = buildRegionArray(row.residenceProvince, row.residenceCity, row.residenceDistrict)
  formData.residenceAddressDetail = row.residenceAddressDetail || ''
  formData.residencePostalCode = row.residencePostalCode || ''
  formData.workLocation = row.workLocation || ''
  formData.education = toNumberOrNull(row.education)
  formData.graduationSchool = row.graduationSchool || ''
  formData.graduationDate = row.graduationDate || ''
  formData.major = row.major || ''
  formData.maritalStatus = toNumberOrNull(row.maritalStatus)
  formData.remark = row.remark || ''
}

const handleEdit = (row) => {
  if (!canOperate('employee:edit')) {
    ElMessage.error('无权限操作')
    return
  }
  isEdit.value = true
  dialogMode.value = 'edit'
  dialogTitle.value = '编辑员工'
  fillForm(row)
  dialogVisible.value = true
}

const handleView = (row) => {
  dialogMode.value = 'view'
  dialogTitle.value = '查看员工'
  fillForm(row)
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  if (!canOperate('employee:delete')) {
    ElMessage.error('无权限操作')
    return
  }
  try {
    await ElMessageBox.confirm('确定要删除该员工吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteEmployee(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleSubmit = async () => {
  const opKey = isEdit.value ? 'employee:edit' : 'employee:create'
  if (!canOperate(opKey)) {
    ElMessage.error('无权限操作')
    return
  }
  if (!formRef.value) return
  
  submitLoading.value = true
  
  try {
    // 校验全表单
    await formRef.value.validate()
    
    // 校验通过，构建完整 payload
    const payload = buildPayload()
    
    // 调用接口
    if (isEdit.value) {
      await updateEmployee(payload)
      ElMessage.success('更新成功')
    } else {
      await saveEmployee(payload)
      ElMessage.success('新增成功')
    }
    
    // 成功后关闭弹窗并刷新列表
    dialogVisible.value = false
    loadData()
  } catch (error) {
    // 校验失败或保存失败
    if (error && typeof error === 'object' && !error.message) {
      // 表单校验失败
      handleValidationError(error)
    } else {
      // API 调用失败
      const errorMsg = error?.response?.data?.message || error?.message || (isEdit.value ? '更新失败' : '新增失败')
      ElMessage.error(errorMsg)
    }
  } finally {
    submitLoading.value = false
  }
}

// 处理表单校验失败：自动跳转到第一个出错的 Tab 并滚动到错误字段
const handleValidationError = (errors) => {
  // errors 是一个对象，key 是字段名，value 是错误信息数组
  const errorFields = Object.keys(errors)
  if (errorFields.length === 0) return
  
  // 获取第一个错误字段
  const firstErrorField = errorFields[0]
  
  // 查找该字段所属的 Tab
  const targetTab = fieldTabMap[firstErrorField]
  if (targetTab && targetTab !== activeTab.value) {
    // 切换到对应的 Tab
    activeTab.value = targetTab
  }
  
  // 提示用户
  ElMessage.warning('请检查表单必填项和格式是否正确')
  
  // 在下一帧滚动到第一个错误字段
  nextTick(() => {
    const errorElement = document.querySelector('.el-form-item.is-error')
    if (errorElement) {
      errorElement.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }
  })
}

const handleDialogClose = () => {
  resetForm()
  dialogMode.value = 'create'
  activeTab.value = 'basic'
  formRef.value?.clearValidate()
}

const resetForm = () => {
  Object.assign(formData, {
    id: null,
    employeeNo: '',
    name: '',
    gender: null,
    idCardNo: '',
    birthDate: '',
    departmentId: null,
    positionId: null,
    supervisorId: null,
    hireDate: '',
    employmentType: null,
    status: null,
    resignDate: '',
    phone: '',
    email: '',
    address: '',
    mailingAddress: '',
    hukouAddress: [],
    hukouAddressDetail: '',
    hukouPostalCode: '',
    residenceAddress: [],
    residenceAddressDetail: '',
    residencePostalCode: '',
    emergencyContactName: '',
    emergencyContactPhone: '',
    emergencyContactAddress: '',
    workLocation: '',
    education: null,
    graduationSchool: '',
    graduationDate: '',
    major: '',
    maritalStatus: null,
    remark: ''
  })
}

// 员工异动相关
const eventDialogVisible = ref(false)
const eventFormRef = ref(null)
const currentEmployee = ref(null)

const eventFormData = reactive({
  employeeId: null,
  eventType: null,
  effectiveDate: '',
  afterDepartmentId: null,
  afterPositionId: null,
  afterResignDate: '',
  reason: '',
  remark: ''
})

const eventFormRules = {
  eventType: [{ required: true, message: '请选择异动类型', trigger: 'change' }],
  effectiveDate: [{ required: true, message: '请选择生效日期', trigger: 'change' }],
  afterDepartmentId: [
    {
      validator: (rule, value, callback) => {
        if (eventFormData.eventType === 1 || eventFormData.eventType === 2) {
          if (!value) return callback(new Error('请选择部门'))
        }
        callback()
      },
      trigger: 'change'
    }
  ],
  afterPositionId: [
    {
      validator: (rule, value, callback) => {
        if (eventFormData.eventType === 1 || eventFormData.eventType === 2) {
          if (!value) return callback(new Error('请选择岗位'))
        }
        callback()
      },
      trigger: 'change'
    }
  ],
  reason: [{ required: true, message: '请输入异动原因', trigger: 'blur' }]
}

// 打开异动弹窗
const handleEmployeeEvent = (row) => {
  if (!canOperate('employee:edit')) {
    ElMessage.error('无权限操作')
    return
  }
  currentEmployee.value = row
  resetEventForm()
  eventFormData.employeeId = row.id
  eventDialogVisible.value = true
}

// 重置异动表单
const resetEventForm = () => {
  Object.assign(eventFormData, {
    employeeId: null,
    eventType: null,
    effectiveDate: '',
    afterDepartmentId: null,
    afterPositionId: null,
    afterResignDate: '',
    reason: '',
    remark: ''
  })
}

// 异动弹窗关闭
const handleEventDialogClose = () => {
  resetEventForm()
  currentEmployee.value = null
  eventFormRef.value?.clearValidate()
}

// 提交异动
const handleEventSubmit = async () => {
  if (!eventFormRef.value) return
  
  try {
    const valid = await eventFormRef.value.validate()
    if (!valid) return
    
    // 构建提交数据
    const payload = {
      employeeId: eventFormData.employeeId,
      eventType: eventFormData.eventType,
      effectiveDate: eventFormData.effectiveDate,
      reason: eventFormData.reason,
      remark: eventFormData.remark
    }
    
    // 根据异动类型添加字段
    if (eventFormData.eventType === 1) {
      // 入职
      payload.afterDepartmentId = eventFormData.afterDepartmentId
      payload.afterPositionId = eventFormData.afterPositionId
      payload.afterHireDate = eventFormData.effectiveDate
      payload.afterStatus = 1 // 在职
    } else if (eventFormData.eventType === 2) {
      // 调岗
      payload.afterDepartmentId = eventFormData.afterDepartmentId
      payload.afterPositionId = eventFormData.afterPositionId
    } else if (eventFormData.eventType === 3) {
      // 离职
      payload.afterStatus = 4 // 离职
      payload.afterResignDate = eventFormData.afterResignDate || eventFormData.effectiveDate
    }
    
    await createEmployeeEvent(payload)
    ElMessage.success('异动事件创建成功')
    eventDialogVisible.value = false
    loadData() // 刷新列表
  } catch (error) {
    if (error && typeof error === 'object' && !error.message) {
      console.log('表单验证失败')
    } else {
      ElMessage.error('创建异动事件失败')
    }
  }
}

// 监听异动类型变化，自动设置离职日期
watch(() => eventFormData.eventType, (newVal) => {
  if (newVal === 3 && eventFormData.effectiveDate) {
    // 离职时，默认离职日期=生效日期
    eventFormData.afterResignDate = eventFormData.effectiveDate
  }
})

// 分页事件处理
const handlePageChange = (newPage) => {
  pageNum.value = newPage
  loadData()
}

const handleSizeChange = (newSize) => {
  pageSize.value = newSize
  pageNum.value = 1 // 改变每页条数时重置到第一页
  loadData()
}

// ===== 排序契约校验器 SortContractGuard =====
// 目的：开发环境下校验前端 sortable 列是否全部在后端白名单内
// 更新规则：后端 EmployeeServiceImpl.applySort() 白名单变更时同步更新
// 最后同步：2026-01-29 (基于 EmployeeServiceImpl.java Line 310-340)

const BACKEND_SORT_WHITELIST = [
  'id',
  'employeeNo',
  'name',
  'hireDate',
  'createTime',
  'deptId',
  'positionId',
  'age'
]

const FRONT_SORT_FIELDS = [
  'employeeNo',
  'name',
  'age',
  'deptId',
  'positionId',
  'createTime'
]

const checkSortContract = () => {
  const backendSet = new Set(BACKEND_SORT_WHITELIST)
  const missingInBackend = FRONT_SORT_FIELDS.filter(field => !backendSet.has(field))
  
  if (missingInBackend.length > 0) {
    // DEV 环境：输出详细错误信息并 throw
    const errorMsg = 
      '[排序契约校验] 前端启用的排序字段不在后端白名单内！\n' +
      `前端声明字段: ${JSON.stringify(FRONT_SORT_FIELDS)}\n` +
      `后端白名单字段: ${JSON.stringify(BACKEND_SORT_WHITELIST)}\n` +
      `❌ 缺失字段: ${JSON.stringify(missingInBackend)}\n` +
      '修复建议:\n' +
      '  1) 后端修复: 在 EmployeeServiceImpl.applySort() 的 switch 中添加对应 case\n' +
      '  2) 前端修复: 将 el-table-column prop 改为后端白名单中的字段名\n' +
      '  3) 同步文档: 更新 docs/employee-list-sort-contract.md'
    
    console.group('[SortContractGuard] 排序契约校验失败')
    console.error(errorMsg)
    console.groupEnd()
    
    throw new Error('[SortContractGuard] 排序契约校验失败，请立即修复！详情见控制台。')
  } else {
    console.log('[排序契约校验] ✅ 前端排序字段全部在后端白名单内')
  }
}

// 仅在开发环境执行校验
if (import.meta.env.DEV) {
  checkSortContract()
}

onMounted(() => {
  Promise.all([loadData(), loadDepartments(), loadPositions()])
})
</script>

<style scoped>
.employee-management {
  width: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* 操作列：永不换行，按钮稳定一行 */
.op-actions {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
}

/* 下拉"更多"按钮尽量紧凑 */
.op-more {
  padding-left: 10px;
  padding-right: 10px;
}

/* 下拉菜单里的"删除"标红 */
:deep(.danger-item) {
  color: var(--el-color-danger);
}

/* 操作列 cell 不换行（可选增强） */
:deep(.el-table .cell) {
  white-space: nowrap;
}
</style>
