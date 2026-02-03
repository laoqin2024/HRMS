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
            <span style="white-space: nowrap;">
              {{ getPositionName(scope.row.positionId) || '-' }}
              <el-tag v-if="getPositionStatus(scope.row.positionId) === 0" size="small" type="info" style="margin-left: 4px;">已禁用</el-tag>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="hireDate" label="入职日期" width="120" sortable="custom" show-overflow-tooltip>
          <template #default="scope">
            {{ toDateString(scope.row.hireDate) || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="户籍省/市" width="110" show-overflow-tooltip>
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
        <!-- 当前状态信息条（仅查看模式显示） -->
        <div v-if="dialogMode === 'view'" style="margin-bottom: 16px; padding: 12px; background: #f5f7fa; border-radius: 4px; border-left: 4px solid #67c23a;">
          <div style="display: flex; gap: 24px; font-size: 13px; color: #606266;">
            <div>
              <span style="color: #909399;">当前状态：</span>
              <span style="font-weight: 500;">{{ currentEmployeeEffectiveStatus.statusLabel }}</span>
            </div>
            <div style="flex: 1;">
              <span style="color: #909399;">最近异动：</span>
              <span style="font-weight: 500;">{{ latestEmployeeEventSummary }}</span>
            </div>
          </div>
        </div>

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

          <!-- 异动记录（仅查看模式显示） -->
          <el-tab-pane v-if="dialogMode === 'view'" label="异动记录" name="events">
            <el-table
              :data="employeeEventList"
              style="width: 100%"
              border
              stripe
              table-layout="fixed"
              v-loading="employeeEventLoading"
              @row-click="handleEmployeeEventRowClick"
            >
              <el-table-column prop="effectiveDate" label="生效日期" width="120" show-overflow-tooltip>
                <template #default="scope">
                  {{ scope.row.effectiveDate || '-' }}
                </template>
              </el-table-column>

              <el-table-column prop="eventType" label="类型" width="90" show-overflow-tooltip>
                <template #default="scope">
                  {{ scope.row.eventTypeName || getEventTypeLabel(scope.row.eventType) }}
                  <el-tag v-if="scope.row.id === currentEmployeeEffectiveStatus.latestEvent?.id" type="success" size="small" style="margin-left: 4px;">当前</el-tag>
                </template>
              </el-table-column>

              <el-table-column label="调入部门" width="160" show-overflow-tooltip>
                <template #default="scope">
                  {{ getDeptName(getAfterDeptId(scope.row)) || '-' }}
                </template>
              </el-table-column>

              <el-table-column label="调入岗位" width="160" show-overflow-tooltip>
                <template #default="scope">
                  {{ getPositionName(getAfterPositionId(scope.row)) || '-' }}
                </template>
              </el-table-column>

              <el-table-column prop="afterStatus" label="状态" width="90" show-overflow-tooltip>
                <template #default="scope">
                  {{ scope.row.afterStatusName || labelOf(statusOptions, getAfterStatus(scope.row)) }}
                </template>
              </el-table-column>

              <el-table-column prop="reason" label="原因" min-width="180" show-overflow-tooltip>
                <template #default="scope">
                  {{ scope.row.reason || '-' }}
                </template>
              </el-table-column>

              <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip>
                <template #default="scope">
                  {{ scope.row.remark || '-' }}
                </template>
              </el-table-column>

              <el-table-column prop="createTime" label="创建时间" width="160" show-overflow-tooltip>
                <template #default="scope">
                  {{ formatDateTime(scope.row.createTime) }}
                </template>
              </el-table-column>

              <el-table-column label="操作" width="100" fixed="right">
                <template #default="scope">
                  <el-button size="small" plain @click.stop="openEmployeeEventDetail(scope.row)">
                    详情
                  </el-button>
                </template>
              </el-table-column>
            </el-table>

            <!-- 分页组件 -->
            <el-pagination
              v-model:current-page="employeeEventPageNum"
              v-model:page-size="employeeEventPageSize"
              :page-sizes="[10, 20, 50, 100]"
              :total="employeeEventTotal"
              layout="total, sizes, prev, pager, next, jumper"
              style="margin-top: 16px; justify-content: flex-end;"
              @size-change="handleEmployeeEventSizeChange"
              @current-change="handleEmployeeEventPageChange"
            />

            <div
              v-if="!employeeEventLoading && employeeEventTotal === 0"
              style="margin-top: 8px; font-size: 12px; color: #909399;"
            >
              暂无异动记录
            </div>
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

    <!-- 异动记录详情弹窗 -->
    <el-dialog
      v-model="employeeEventDetailVisible"
      title="异动记录详情"
      width="680px"
      @close="handleEmployeeEventDetailClose"
    >
      <!-- 摘要展示区 -->
      <div style="margin-bottom: 16px; padding: 12px; background: #f5f7fa; border-radius: 4px; border-left: 4px solid #409eff;">
        <div style="display: flex; align-items: center; justify-content: space-between;">
          <div style="font-size: 13px; color: #606266; font-weight: 500;">
            <span style="color: #909399;">摘要：</span>{{ buildEmployeeEventSummaryText(employeeEventDetail) }}
          </div>
          <el-tag v-if="employeeEventDetail?.id === currentEmployeeEffectiveStatus.latestEvent?.id" type="success" size="small">当前生效</el-tag>
        </div>
      </div>

      <el-descriptions :column="2" border>
        <el-descriptions-item label="生效日期">
          {{ employeeEventDetail?.effectiveDate || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="异动类型">
          {{ employeeEventDetail?.eventTypeName || getEventTypeLabel(employeeEventDetail?.eventType) }}
        </el-descriptions-item>

        <el-descriptions-item label="调入部门">
          {{ getDeptName(getAfterDeptId(employeeEventDetail)) || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="调入岗位">
          {{ getPositionName(getAfterPositionId(employeeEventDetail)) || '-' }}
        </el-descriptions-item>

        <el-descriptions-item label="变更后状态">
          {{ employeeEventDetail?.afterStatusName || labelOf(statusOptions, getAfterStatus(employeeEventDetail)) }}
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">
          {{ formatDateTime(employeeEventDetail?.createTime) }}
        </el-descriptions-item>

        <el-descriptions-item label="原因" :span="2">
          {{ employeeEventDetail?.reason || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">
          {{ employeeEventDetail?.remark || '-' }}
        </el-descriptions-item>
      </el-descriptions>

      <!-- 变更对比 -->
      <div style="margin-top: 20px;">
        <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px;">
          <h4 style="margin: 0; font-size: 14px; font-weight: 600;">变更对比</h4>
          <el-button 
            size="small" 
            plain 
            @click="showUnchangedDiff = !showUnchangedDiff"
            :disabled="unchangedEmployeeEventDiffRows.length === 0"
          >
            {{ showUnchangedDiff ? '收起未变更项' : (unchangedEmployeeEventDiffRows.length > 0 ? `展开未变更项（${unchangedEmployeeEventDiffRows.length}）` : '无未变更项') }}
          </el-button>
        </div>
        <el-table 
          :data="displayedEmployeeEventDiffRows" 
          border 
          stripe 
          style="width: 100%"
          :row-class-name="getEmployeeEventDiffRowClass"
          highlight-current-row
          @row-click="handleEmployeeEventDiffRowClick"
        >
          <el-table-column label="字段" width="120">
            <template #default="scope">
              <span>{{ scope.row.fieldLabel }}</span>
              <el-tag v-if="scope.row.changed" type="warning" size="small" style="margin-left: 8px;">已变更</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="beforeText" label="变更前" show-overflow-tooltip />
          <el-table-column prop="afterText" label="变更后" show-overflow-tooltip />
          <el-table-column label="操作" width="90" fixed="right">
            <template #default="scope">
              <el-button
                v-if="scope.row.changed"
                size="small"
                plain
                @click.stop="copyEmployeeEventDiffRowText(scope.row)"
              >
                复制
              </el-button>
              <span v-else style="color:#909399;font-size:12px;">-</span>
            </template>
          </el-table-column>
        </el-table>

        <!-- 未变更项折叠区 -->
        <div v-if="showUnchangedDiff" style="margin-top: 12px;">
          <div style="margin-bottom: 8px; font-size: 13px; font-weight: 600; color: #303133;">未变更项</div>
          <el-table
            :data="unchangedEmployeeEventDiffRows"
            border
            stripe
            style="width: 100%"
            :row-class-name="getEmployeeEventDiffRowClass"
          >
            <el-table-column label="字段" width="120">
              <template #default="scope">
                <span>{{ scope.row.fieldLabel }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="beforeText" label="变更前" show-overflow-tooltip />
            <el-table-column prop="afterText" label="变更后" show-overflow-tooltip />
          </el-table>
        </div>
      </div>

      <template #footer>
        <div class="event-detail-footer">
          <div class="event-detail-footer__left">
            <el-button 
              @click="showPrevEmployeeEvent" 
              :disabled="!canGoPrev || isCrossPaging"
              :loading="isCrossPaging"
            >
              上一条
            </el-button>
            <el-button 
              @click="showNextEmployeeEvent" 
              :disabled="!canGoNext || isCrossPaging"
              :loading="isCrossPaging"
            >
              下一条
            </el-button>
            <span class="event-detail-footer__hint">支持键盘 ← →</span>
            <span class="event-detail-footer__hint">第 {{ currentEmployeeEventNo }} 条 / 共 {{ employeeEventTotalCount }} 条</span>
          </div>

          <div class="event-detail-footer__right">
            <el-input-number
              v-model="jumpEmployeeEventNo"
              :min="1"
              :max="maxJumpEmployeeEventNo"
              :disabled="employeeEventTotalCount === 0 || isCrossPaging"
              size="small"
              style="width: 140px;"
            />
            <el-button
              size="small"
              :disabled="employeeEventTotalCount === 0 || isCrossPaging"
              :loading="isCrossPaging"
              @click="jumpToEmployeeEventNo"
            >
              跳转
            </el-button>
            <el-button @click="copyEmployeeEventDetailText" :disabled="!employeeEventDetail">复制全部</el-button>
            <el-button @click="copyEmployeeEventChangedOnlyText" :disabled="!employeeEventDetail">复制仅变更项</el-button>
            <el-button
              @click="copyEmployeeEventDiffRowText(selectedEmployeeEventDiffRow)"
              :disabled="!selectedEmployeeEventDiffRow || !selectedEmployeeEventDiffRow.changed"
            >
              复制当前变更项
            </el-button>
            <el-button @click="exportEmployeeEventDetailTextFile" :disabled="!employeeEventDetail">导出详情(.txt)</el-button>
            <el-button @click="exportEmployeeEventChangedOnlyTextFile" :disabled="!employeeEventDetail">导出仅变更(.txt)</el-button>
            <el-button @click="exportEmployeeEventDetailMarkdownFile" :disabled="!employeeEventDetail">导出详情(.md)</el-button>
            <el-button @click="exportEmployeeEventChangedOnlyMarkdownFile" :disabled="!employeeEventDetail">导出仅变更(.md)</el-button>
            <el-button type="primary" @click="employeeEventDetailVisible = false">关闭</el-button>
          </div>
        </div>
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
              <el-option v-for="pos in enabledEventPositionOptions" :key="pos.id" :label="formatPositionLabel(pos)" :value="pos.id" />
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
              <el-option v-for="pos in enabledEventPositionOptions" :key="pos.id" :label="formatPositionLabel(pos)" :value="pos.id" />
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
import { ref, reactive, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { getEmployeeList, saveEmployee, updateEmployee, deleteEmployee } from '@/api/employee'
import { getDepartmentList } from '@/api/department'
import { getPositionList } from '@/api/position'
import { createEmployeeEvent, listEmployeeEvents } from '@/api/employeeEvent'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePermission } from '@/utils/permission'
import { readPageHeaders } from '@/utils/pageHeaders'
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


// ===== 异动记录（查看详情专用） =====
const employeeEventList = ref([])
const employeeEventLoading = ref(false)
let employeeEventLoadSeq = 0
const employeeEventPageNum = ref(1)
const employeeEventPageSize = ref(10)
const employeeEventTotal = ref(0)

// 异动记录懒加载标记（避免反复请求）
const employeeEventLoaded = ref(false)

// 异动记录详情弹窗
const employeeEventDetailVisible = ref(false)
const employeeEventDetail = ref(null)
const employeeEventDiffRows = ref([])
const onlyShowChangedDiff = ref(true)
const currentEmployeeEventIndex = ref(-1)
const showUnchangedDiff = ref(false)
const selectedEmployeeEventDiffRow = ref(null)
const pendingCrossPageOpen = ref(null)
const isCrossPaging = ref(false)
const crossPageSeq = ref(0)
const jumpEmployeeEventNo = ref(1)

const displayedEmployeeEventDiffRows = computed(() => {
  return employeeEventDiffRows.value.filter(row => row.changed)
})

const unchangedEmployeeEventDiffRows = computed(() => {
  return employeeEventDiffRows.value.filter(row => !row.changed)
})

// 判断是否可以上一条（包含跨页）
const canGoPrev = computed(() => {
  if (currentEmployeeEventIndex.value > 0) return true
  if (employeeEventPageNum.value > 1) return true
  return false
})

// 判断是否可以下一条（包含跨页）
const canGoNext = computed(() => {
  if (currentEmployeeEventIndex.value < employeeEventList.value.length - 1) return true
  if (employeeEventPageNum.value * employeeEventPageSize.value < employeeEventTotal.value) return true
  return false
})

const currentEmployeeEventNo = computed(() => {
  if (currentEmployeeEventIndex.value < 0) return 0
  const base = (employeeEventPageNum.value - 1) * employeeEventPageSize.value
  return base + currentEmployeeEventIndex.value + 1
})

const employeeEventTotalCount = computed(() => {
  return Number(employeeEventTotal.value || 0)
})

const maxJumpEmployeeEventNo = computed(() => {
  return employeeEventTotalCount.value > 0 ? employeeEventTotalCount.value : 1
})

const currentEmployeeEffectiveStatus = computed(() => {
  if (!employeeEventList.value || employeeEventList.value.length === 0) {
    // 无异动记录：回退到员工表单 status
    const statusValue = formData.status
    const statusLabel = labelOf(statusOptions, statusValue) || '-'
    return { statusValue, statusLabel, latestEvent: null }
  }

  // 从当前已加载的异动记录中找最新生效的一条
  let latestEvent = null
  let maxEffectiveDate = ''
  let maxCreateTime = ''

  for (const ev of employeeEventList.value) {
    const effectiveDate = ev.effectiveDate || ''
    const createTime = ev.createTime || ''

    if (effectiveDate > maxEffectiveDate || 
        (effectiveDate === maxEffectiveDate && createTime > maxCreateTime)) {
      maxEffectiveDate = effectiveDate
      maxCreateTime = createTime
      latestEvent = ev
    }
  }

  if (!latestEvent) {
    const statusValue = formData.status
    const statusLabel = labelOf(statusOptions, statusValue) || '-'
    return { statusValue, statusLabel, latestEvent: null }
  }

  const statusValue = getAfterStatus(latestEvent)
  const statusLabel = labelOf(statusOptions, statusValue) || '-'
  return { statusValue, statusLabel, latestEvent }
})

const latestEmployeeEventSummary = computed(() => {
  const latestEvent = currentEmployeeEffectiveStatus.value.latestEvent
  return latestEvent ? buildEmployeeEventSummaryText(latestEvent) : '-'
})

const currentViewedEmployeeId = computed(() => {
  return formData.id || currentEmployee.value?.id || employeeEventDetail.value?.employeeId || null
})

const openEmployeeEventDetail = (row) => {
  // C3: 使用列表内最新对象快照，避免引用过期
  const latest = employeeEventList.value.find(x => x.id === row?.id) || row
  employeeEventDetail.value = latest || null
  employeeEventDiffRows.value = buildEmployeeEventDiffRows(latest)
  showUnchangedDiff.value = false
  selectedEmployeeEventDiffRow.value = null
  
  // 计算当前记录在列表中的索引
  if (latest && employeeEventList.value.length > 0) {
    const index = employeeEventList.value.findIndex(item => item.id === latest.id)
    currentEmployeeEventIndex.value = index
  } else {
    currentEmployeeEventIndex.value = -1
  }
  
  employeeEventDetailVisible.value = true
  jumpEmployeeEventNo.value = currentEmployeeEventNo.value || 1
}

const handleEmployeeEventRowClick = (row) => {
  openEmployeeEventDetail(row)
}

const openEmployeeEventAtPage = async (targetPageNum, openWhich, targetIndex = null) => {
  const employeeId = currentViewedEmployeeId.value
  if (!employeeId) return false

  // 跨页加载锁：防连点并发
  if (isCrossPaging.value) return false

  isCrossPaging.value = true
  const op = ++crossPageSeq.value
  pendingCrossPageOpen.value = { direction: openWhich, targetIndex }

  try {
    employeeEventPageNum.value = targetPageNum
    const result = await loadEmployeeEvents(employeeId)

    // 旧操作丢弃
    if (op !== crossPageSeq.value) return false
    if (!result?.ok) return false

    // 回执校验（后端不返回时跳过）
    if (result.pageNum !== null && result.pageNum !== targetPageNum) {
      ElMessage.warning('分页回执异常，已取消打开（避免串数据）')
      return false
    }
    if (result.pageSize !== null && result.pageSize !== employeeEventPageSize.value) {
      ElMessage.warning('分页大小回执异常，已取消打开')
      return false
    }
    if (result.total !== null) {
      employeeEventTotal.value = result.total
    }

    const list = employeeEventList.value || []
    let row = null

    if (typeof targetIndex === 'number' && targetIndex >= 0 && targetIndex < list.length) {
      row = list[targetIndex]
    } else {
      row = openWhich === 'first' ? list[0] : list[list.length - 1]
    }

    if (!row) {
      ElMessage.warning('该页无记录，无法打开详情')
      return false
    }

    openEmployeeEventDetail(row)
    return true
  } finally {
    pendingCrossPageOpen.value = null
    isCrossPaging.value = false
  }
}

const showPrevEmployeeEvent = async () => {
  // 当前页内有上一条
  if (currentEmployeeEventIndex.value > 0) {
    const prevIndex = currentEmployeeEventIndex.value - 1
    const prevRow = employeeEventList.value[prevIndex]
    if (prevRow) {
      employeeEventDetail.value = prevRow
      employeeEventDiffRows.value = buildEmployeeEventDiffRows(prevRow)
      showUnchangedDiff.value = false
      selectedEmployeeEventDiffRow.value = null
      currentEmployeeEventIndex.value = prevIndex
      jumpEmployeeEventNo.value = currentEmployeeEventNo.value || 1
    }
    return
  }

  // 跨页：到上一页的最后一条（必须 await）
  if (employeeEventPageNum.value > 1) {
    await openEmployeeEventAtPage(employeeEventPageNum.value - 1, 'last')
  }
}

const showNextEmployeeEvent = async () => {
  // 当前页内有下一条
  if (currentEmployeeEventIndex.value < employeeEventList.value.length - 1) {
    const nextIndex = currentEmployeeEventIndex.value + 1
    const nextRow = employeeEventList.value[nextIndex]
    if (nextRow) {
      employeeEventDetail.value = nextRow
      employeeEventDiffRows.value = buildEmployeeEventDiffRows(nextRow)
      showUnchangedDiff.value = false
      selectedEmployeeEventDiffRow.value = null
      currentEmployeeEventIndex.value = nextIndex
      jumpEmployeeEventNo.value = currentEmployeeEventNo.value || 1
    }
    return
  }

  // 跨页：到下一页的第一条（必须 await）
  if (employeeEventPageNum.value * employeeEventPageSize.value < employeeEventTotal.value) {
    await openEmployeeEventAtPage(employeeEventPageNum.value + 1, 'first')
  }
}

const jumpToEmployeeEventNo = async () => {
  const total = employeeEventTotalCount.value
  if (!total) {
    ElMessage.warning('暂无可跳转记录')
    return
  }

  let n = Number(jumpEmployeeEventNo.value)
  if (!Number.isFinite(n)) n = 1
  if (n < 1) n = 1
  if (n > total) n = total

  // 计算目标页与页内索引（n 从 1 开始）
  const size = employeeEventPageSize.value
  const targetPage = Math.ceil(n / size)
  const targetIndex = (n - 1) % size

  // 若目标就在当前页，直接打开对应 index
  if (targetPage === employeeEventPageNum.value) {
    const row = employeeEventList.value?.[targetIndex]
    if (!row) {
      ElMessage.warning('该位置无记录')
      return
    }
    openEmployeeEventDetail(row)
    return
  }

  // 跨页：await 加载并打开指定 index
  await openEmployeeEventAtPage(targetPage, 'first', targetIndex)
}

const handleEmployeeEventDetailKeydown = (e) => {
  if (isCrossPaging.value) return
  
  // 防止在输入框内误触
  const target = e.target
  if (target && (
    target.tagName === 'INPUT' ||
    target.tagName === 'TEXTAREA' ||
    target.isContentEditable
  )) {
    return
  }
  
  // 左箭头：上一条
  if (e.key === 'ArrowLeft') {
    e.preventDefault()
    if (canGoPrev.value) {
      showPrevEmployeeEvent()
    }
  }
  
  // 右箭头：下一条
  if (e.key === 'ArrowRight') {
    e.preventDefault()
    if (canGoNext.value) {
      showNextEmployeeEvent()
    }
  }
  
  // Esc：关闭弹窗
  if (e.key === 'Escape') {
    employeeEventDetailVisible.value = false
  }
}

const handleEmployeeEventDetailClose = () => {
  employeeEventDetailVisible.value = false
  employeeEventDetail.value = null
  employeeEventDiffRows.value = []
  onlyShowChangedDiff.value = true
  currentEmployeeEventIndex.value = -1
  showUnchangedDiff.value = false
  selectedEmployeeEventDiffRow.value = null
  pendingCrossPageOpen.value = null
  isCrossPaging.value = false
  jumpEmployeeEventNo.value = 1
}

const safeParseJson = (str) => {
  if (!str || typeof str !== 'string') return null
  try {
    return JSON.parse(str)
  } catch (e) {
    return null
  }
}

const getSnapshotValue = (ev, which, keys) => {
  if (!ev) return null

  // 1) 先尝试直接字段（后端未来可能直接返回）
  for (const k of keys) {
    if (ev[k] !== undefined && ev[k] !== null && ev[k] !== '') return ev[k]
  }

  // 2) 再从 snapshot JSON 里取
  const raw = which === 'before' ? ev.beforeSnapshot : ev.afterSnapshot
  const obj = safeParseJson(raw)
  if (!obj) return null

  for (const k of keys) {
    if (obj[k] !== undefined && obj[k] !== null && obj[k] !== '') return obj[k]
  }

  return null
}

const getAfterDeptId = (ev) => getSnapshotValue(ev, 'after', ['afterDepartmentId', 'afterDeptId', 'deptId', 'departmentId'])
const getAfterPositionId = (ev) => getSnapshotValue(ev, 'after', ['afterPositionId', 'afterPosId', 'positionId'])
const getAfterStatus = (ev) => getSnapshotValue(ev, 'after', ['afterStatus', 'status'])

const buildEmployeeEventDiffRows = (ev) => {
  if (!ev) return []

  const before = safeParseJson(ev.beforeSnapshot)
  const after = safeParseJson(ev.afterSnapshot)

  if (!before && !after) return []

  // 局部工具函数：归一化数值（处理字符串数字）
  const toNumOrNull = (v) => {
    if (v === undefined || v === null || v === '') return null
    const n = Number(v)
    return Number.isNaN(n) ? null : n
  }

  // 局部工具函数：归一化日期（处理空串）
  const toDateOrDash = (v) => {
    if (v === undefined || v === null || v === '') return '-'
    return toDateString(v) || String(v) || '-'
  }

  const rows = []

  // 部门
  const beforeDeptId = toNumOrNull(before?.deptId ?? before?.departmentId)
  const afterDeptId = toNumOrNull(after?.deptId ?? after?.departmentId)
  const beforeDeptText = getDeptName(beforeDeptId) || '-'
  const afterDeptText = getDeptName(afterDeptId) || '-'
  rows.push({
    fieldLabel: '部门',
    beforeText: beforeDeptText,
    afterText: afterDeptText,
    changed: beforeDeptText !== afterDeptText
  })

  // 岗位
  const beforePosId = toNumOrNull(before?.positionId)
  const afterPosId = toNumOrNull(after?.positionId)
  const beforePosText = getPositionName(beforePosId) || '-'
  const afterPosText = getPositionName(afterPosId) || '-'
  rows.push({
    fieldLabel: '岗位',
    beforeText: beforePosText,
    afterText: afterPosText,
    changed: beforePosText !== afterPosText
  })

  // 状态
  const beforeStatus = toNumOrNull(before?.status)
  const afterStatus = toNumOrNull(after?.status)
  const beforeStatusText = labelOf(statusOptions, beforeStatus) || '-'
  const afterStatusText = labelOf(statusOptions, afterStatus) || '-'
  rows.push({
    fieldLabel: '状态',
    beforeText: beforeStatusText,
    afterText: afterStatusText,
    changed: beforeStatusText !== afterStatusText
  })

  // 入职日期
  const beforeHireDate = toDateOrDash(before?.hireDate)
  const afterHireDate = toDateOrDash(after?.hireDate)
  rows.push({
    fieldLabel: '入职日期',
    beforeText: beforeHireDate,
    afterText: afterHireDate,
    changed: beforeHireDate !== afterHireDate
  })

  // 离职日期
  const beforeResignDate = toDateOrDash(before?.resignDate)
  const afterResignDate = toDateOrDash(after?.resignDate)
  rows.push({
    fieldLabel: '离职日期',
    beforeText: beforeResignDate,
    afterText: afterResignDate,
    changed: beforeResignDate !== afterResignDate
  })

  return rows
}

const buildEmployeeEventSummaryText = (ev) => {
  if (!ev) return '-'

  const effectiveDate = ev.effectiveDate || '-'
  const eventType = ev.eventType

  // 解析 snapshot
  const before = safeParseJson(ev.beforeSnapshot)
  const after = safeParseJson(ev.afterSnapshot)

  // 局部工具函数（复用 buildEmployeeEventDiffRows 的逻辑）
  const toNumOrNull = (v) => {
    if (v === undefined || v === null || v === '') return null
    const n = Number(v)
    return Number.isNaN(n) ? null : n
  }

  if (eventType === 2) {
    // 调岗
    const beforeDeptId = toNumOrNull(before?.deptId ?? before?.departmentId)
    const beforePosId = toNumOrNull(before?.positionId)
    const afterDeptId = toNumOrNull(after?.deptId ?? after?.departmentId)
    const afterPosId = toNumOrNull(after?.positionId)

    const beforeDept = getDeptName(beforeDeptId) || '-'
    const beforePos = getPositionName(beforePosId) || '-'
    const afterDept = getDeptName(afterDeptId) || '-'
    const afterPos = getPositionName(afterPosId) || '-'

    return `在 ${effectiveDate} 从【${beforeDept}/${beforePos}】调至【${afterDept}/${afterPos}】`
  } else if (eventType === 1) {
    // 入职
    const afterDeptId = toNumOrNull(after?.deptId ?? after?.departmentId)
    const afterPosId = toNumOrNull(after?.positionId)

    const afterDept = getDeptName(afterDeptId) || '-'
    const afterPos = getPositionName(afterPosId) || '-'

    return `在 ${effectiveDate} 入职至【${afterDept}/${afterPos}】`
  } else if (eventType === 3) {
    // 离职
    const afterStatus = toNumOrNull(after?.status)
    const afterStatusText = labelOf(statusOptions, afterStatus) || '-'

    return `在 ${effectiveDate} 办理离职，状态变更为【${afterStatusText}】`
  }

  return '-'
}

const getEmployeeEventDiffRowClass = ({ row }) => {
  return row.changed ? 'diff-row-changed' : 'diff-row-unchanged'
}


const handleEmployeeEventDiffRowClick = (row) => {
  selectedEmployeeEventDiffRow.value = row || null
}

const copyEmployeeEventDiffRowText = async (row) => {
  if (!row) {
    ElMessage.warning('请先选择一个变更项')
    return
  }
  if (!row.changed) {
    ElMessage.warning('该项无变更')
    return
  }
  const text = `${row.fieldLabel}：${row.beforeText} -> ${row.afterText}`
  try {
    if (navigator?.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
      ElMessage.success('已复制当前变更项')
      return
    }
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.setAttribute('readonly', 'readonly')
    textarea.style.position = 'fixed'
    textarea.style.left = '-9999px'
    textarea.style.top = '-9999px'
    document.body.appendChild(textarea)
    textarea.select()
    const ok = document.execCommand('copy')
    document.body.removeChild(textarea)
    if (ok) ElMessage.success('已复制当前变更项')
    else ElMessage.error('复制失败')
  } catch (e) {
    ElMessage.error('复制失败')
  }
}

const buildEmployeeEventDetailText = (ev) => {
  if (!ev) return ''
  const effectiveDate = ev.effectiveDate || '-'
  const eventType = ev.eventTypeName || getEventTypeLabel(ev.eventType)
  const afterDept = getDeptName(getAfterDeptId(ev)) || '-'
  const afterPos = getPositionName(getAfterPositionId(ev)) || '-'
  const afterStatus = ev.afterStatusName || labelOf(statusOptions, getAfterStatus(ev)) || '-'
  const reason = ev.reason || '-'
  const remark = ev.remark || '-'
  const createTime = formatDateTime(ev.createTime)

  // 新增员工信息
  const empName = ev.employeeName || currentEmployee.value?.name || formData.name || '-'
  const empNo = ev.employeeNo || currentEmployee.value?.employeeNo || formData.employeeNo || '-'

  // 纯文本，方便粘贴到 IM/邮件/工单
  const lines = [
    `异动记录详情`,
    `员工：${empName}（${empNo}）`,
    `摘要：${buildEmployeeEventSummaryText(ev)}`,
    `生效日期：${effectiveDate}`,
    `异动类型：${eventType}`,
    `调入部门：${afterDept}`,
    `调入岗位：${afterPos}`,
    `变更后状态：${afterStatus}`,
    `原因：${reason}`,
    `备注：${remark}`,
    `创建时间：${createTime}`
  ]

  // 追加变更对比
  const diffRows = buildEmployeeEventDiffRows(ev)
  const changedRows = diffRows.filter(r => r.changed)
  lines.push('')
  lines.push('变更对比：')
  if (changedRows.length === 0) {
    lines.push('无')
  } else {
    changedRows.forEach(r => {
      lines.push(`${r.fieldLabel}：${r.beforeText} -> ${r.afterText}`)
    })
  }

  return lines.join('\n')
}

const buildEmployeeEventChangedOnlyText = (ev) => {
  if (!ev) return ''
  
  const effectiveDate = ev.effectiveDate || '-'
  const eventType = ev.eventTypeName || getEventTypeLabel(ev.eventType)

  // 新增员工信息
  const empName = ev.employeeName || currentEmployee.value?.name || formData.name || '-'
  const empNo = ev.employeeNo || currentEmployee.value?.employeeNo || formData.employeeNo || '-'

  // 纯文本，仅包含摘要 + 基本信息 + 变更项
  const lines = [
    `异动记录详情（仅变更项）`,
    `员工：${empName}（${empNo}）`,
    `摘要：${buildEmployeeEventSummaryText(ev)}`,
    `生效日期：${effectiveDate}`,
    `异动类型：${eventType}`
  ]

  // 追加变更对比（仅变更项）
  const diffRows = buildEmployeeEventDiffRows(ev)
  const changedRows = diffRows.filter(r => r.changed)
  lines.push('')
  lines.push('变更对比：')
  if (changedRows.length === 0) {
    lines.push('无')
  } else {
    changedRows.forEach(r => {
      lines.push(`${r.fieldLabel}：${r.beforeText} -> ${r.afterText}`)
    })
  }

  return lines.join('\n')
}

const copyEmployeeEventDetailText = async () => {
  const text = buildEmployeeEventDetailText(employeeEventDetail.value)
  if (!text) {
    ElMessage.warning('暂无可复制内容')
    return
  }
  try {
    // 优先使用现代剪贴板 API
    if (navigator?.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
      ElMessage.success('已复制')
      return
    }

    // 兼容降级：使用 textarea + execCommand
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.setAttribute('readonly', 'readonly')
    textarea.style.position = 'fixed'
    textarea.style.left = '-9999px'
    textarea.style.top = '-9999px'
    document.body.appendChild(textarea)
    textarea.select()
    const ok = document.execCommand('copy')
    document.body.removeChild(textarea)

    if (ok) {
      ElMessage.success('已复制')
    } else {
      ElMessage.error('复制失败')
    }
  } catch (e) {
    ElMessage.error('复制失败')
  }
}

const copyEmployeeEventChangedOnlyText = async () => {
  const text = buildEmployeeEventChangedOnlyText(employeeEventDetail.value)
  if (!text) {
    ElMessage.warning('暂无可复制内容')
    return
  }
  try {
    // 优先使用现代剪贴板 API
    if (navigator?.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
      ElMessage.success('已复制（仅变更项）')
      return
    }

    // 兼容降级：使用 textarea + execCommand
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.setAttribute('readonly', 'readonly')
    textarea.style.position = 'fixed'
    textarea.style.left = '-9999px'
    textarea.style.top = '-9999px'
    document.body.appendChild(textarea)
    textarea.select()
    const ok = document.execCommand('copy')
    document.body.removeChild(textarea)

    if (ok) {
      ElMessage.success('已复制（仅变更项）')
    } else {
      ElMessage.error('复制失败')
    }
  } catch (e) {
    ElMessage.error('复制失败')
  }
}

const sanitizeFilename = (name) => {
  if (!name) return '-'
  return String(name).replace(/[/\\:*?"<>|]/g, '_').trim() || '-'
}

const mdEscape = (v) => {
  if (v === undefined || v === null || v === '') return '-'
  return String(v).replace(/\|/g, '\\|')
}

const downloadTextFile = (filename, text) => {
  if (!text) {
    ElMessage.warning('暂无可导出内容')
    return
  }
  try {
    const blob = new Blob([text], { type: 'text/plain;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = filename
    a.style.display = 'none'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error('导出失败')
  }
}

const exportEmployeeEventDetailTextFile = () => {
  const ev = employeeEventDetail.value
  if (!ev) {
    ElMessage.warning('暂无可导出内容')
    return
  }
  const text = buildEmployeeEventDetailText(ev)
  const empNo = sanitizeFilename(ev.employeeNo || currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const empName = sanitizeFilename(ev.employeeName || currentEmployee.value?.name || formData.name || '-')
  const effectiveDate = sanitizeFilename(ev.effectiveDate || '-')
  const eventType = sanitizeFilename(ev.eventTypeName || getEventTypeLabel(ev.eventType) || '-')
  const filename = `${empNo}_${empName}_${effectiveDate}_${eventType}_${ev.id || 'unknown'}.txt`
  downloadTextFile(filename, text)
}

const exportEmployeeEventChangedOnlyTextFile = () => {
  const ev = employeeEventDetail.value
  if (!ev) {
    ElMessage.warning('暂无可导出内容')
    return
  }
  const text = buildEmployeeEventChangedOnlyText(ev)
  const empNo = sanitizeFilename(ev.employeeNo || currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const empName = sanitizeFilename(ev.employeeName || currentEmployee.value?.name || formData.name || '-')
  const effectiveDate = sanitizeFilename(ev.effectiveDate || '-')
  const eventType = sanitizeFilename(ev.eventTypeName || getEventTypeLabel(ev.eventType) || '-')
  const filename = `${empNo}_${empName}_${effectiveDate}_${eventType}_仅变更项_${ev.id || 'unknown'}.txt`
  downloadTextFile(filename, text)
}

const buildEmployeeEventPageExportText = (list) => {
  if (!list || list.length === 0) return ''
  
  const empName = currentEmployee.value?.name || formData.name || '-'
  const empNo = currentEmployee.value?.employeeNo || formData.employeeNo || '-'
  
  const lines = [
    `异动记录列表导出`,
    `员工：${empName}（${empNo}）`,
    `页码：第 ${employeeEventPageNum.value} 页，每页 ${employeeEventPageSize.value} 条`,
    `导出时间：${formatDateTime(new Date())}`,
    ``,
    `共 ${list.length} 条记录`,
    ``,
    `========================================`,
    ``
  ]
  
  list.forEach((ev, idx) => {
    lines.push(`【记录 ${idx + 1}】`)
    lines.push(`生效日期：${ev.effectiveDate || '-'}`)
    lines.push(`异动类型：${ev.eventTypeName || getEventTypeLabel(ev.eventType)}`)
    lines.push(`摘要：${buildEmployeeEventSummaryText(ev)}`)
    lines.push(``)
    
    const diffRows = buildEmployeeEventDiffRows(ev)
    const changedRows = diffRows.filter(r => r.changed)
    if (changedRows.length > 0) {
      lines.push(`变更对比：`)
      changedRows.forEach(r => {
        lines.push(`  ${r.fieldLabel}：${r.beforeText} -> ${r.afterText}`)
      })
    } else {
      lines.push(`变更对比：无`)
    }
    
    lines.push(``)
    lines.push(`---`)
    lines.push(``)
  })
  
  return lines.join('\n')
}

const exportEmployeeEventCurrentPageTextFile = () => {
  const list = employeeEventList.value
  if (!list || list.length === 0) {
    ElMessage.warning('当前页无记录，无法导出')
    return
  }
  const text = buildEmployeeEventPageExportText(list)
  const empNo = sanitizeFilename(currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const empName = sanitizeFilename(currentEmployee.value?.name || formData.name || '-')
  const filename = `${empNo}_${empName}_异动记录_p${employeeEventPageNum.value}_s${employeeEventPageSize.value}.txt`
  downloadTextFile(filename, text)
}

const buildEmployeeEventDetailMarkdown = (ev) => {
  if (!ev) return ''
  
  const empName = mdEscape(ev.employeeName || currentEmployee.value?.name || formData.name || '-')
  const empNo = mdEscape(ev.employeeNo || currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const effectiveDate = mdEscape(ev.effectiveDate || '-')
  const eventType = mdEscape(ev.eventTypeName || getEventTypeLabel(ev.eventType) || '-')
  const evId = mdEscape(ev.id ?? '-')
  const createTime = mdEscape(formatDateTime(ev.createTime))
  const summary = mdEscape(buildEmployeeEventSummaryText(ev))
  
  const afterDept = mdEscape(getDeptName(getAfterDeptId(ev)) || '-')
  const afterPos = mdEscape(getPositionName(getAfterPositionId(ev)) || '-')
  const afterStatus = mdEscape(ev.afterStatusName || labelOf(statusOptions, getAfterStatus(ev)) || '-')
  const reason = mdEscape(ev.reason || '-')
  const remark = mdEscape(ev.remark || '-')
  
  const lines = [
    `# 异动记录详情`,
    ``,
    `- 员工：${empName}（${empNo}）`,
    `- 生效日期：${effectiveDate}`,
    `- 异动类型：${eventType}`,
    `- 异动ID：${evId}`,
    `- 创建时间：${createTime}`,
    `- 摘要：${summary}`,
    ``,
    `## 基本信息`,
    ``,
    `| 字段 | 值 |`,
    `| --- | --- |`,
    `| 调入部门 | ${afterDept} |`,
    `| 调入岗位 | ${afterPos} |`,
    `| 变更后状态 | ${afterStatus} |`,
    `| 原因 | ${reason} |`,
    `| 备注 | ${remark} |`,
    ``,
    `## 变更对比`,
    ``,
    `| 字段 | 变更前 | 变更后 | 是否变更 |`,
    `| --- | --- | --- | --- |`
  ]
  
  const diffRows = buildEmployeeEventDiffRows(ev)
  diffRows.forEach(row => {
    const fieldLabel = mdEscape(row.fieldLabel)
    const beforeText = mdEscape(row.beforeText)
    const afterText = mdEscape(row.afterText)
    const changedMark = row.changed ? '✅' : ''
    lines.push(`| ${fieldLabel} | ${beforeText} | ${afterText} | ${changedMark} |`)
  })
  
  return lines.join('\n')
}

const buildEmployeeEventChangedOnlyMarkdown = (ev) => {
  if (!ev) return ''
  
  const empName = mdEscape(ev.employeeName || currentEmployee.value?.name || formData.name || '-')
  const empNo = mdEscape(ev.employeeNo || currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const effectiveDate = mdEscape(ev.effectiveDate || '-')
  const eventType = mdEscape(ev.eventTypeName || getEventTypeLabel(ev.eventType) || '-')
  const evId = mdEscape(ev.id ?? '-')
  const summary = mdEscape(buildEmployeeEventSummaryText(ev))
  
  const lines = [
    `# 异动记录详情（仅变更项）`,
    ``,
    `- 员工：${empName}（${empNo}）`,
    `- 生效日期：${effectiveDate}`,
    `- 异动类型：${eventType}`,
    `- 异动ID：${evId}`,
    `- 摘要：${summary}`,
    ``,
    `## 变更对比（仅变更项）`,
    ``,
    `| 字段 | 变更前 | 变更后 |`,
    `| --- | --- | --- |`
  ]
  
  const diffRows = buildEmployeeEventDiffRows(ev)
  const changedRows = diffRows.filter(r => r.changed)
  
  if (changedRows.length === 0) {
    lines.push(`| 无 | - | - |`)
  } else {
    changedRows.forEach(row => {
      const fieldLabel = mdEscape(row.fieldLabel)
      const beforeText = mdEscape(row.beforeText)
      const afterText = mdEscape(row.afterText)
      lines.push(`| ${fieldLabel} | ${beforeText} | ${afterText} |`)
    })
  }
  
  return lines.join('\n')
}

const buildEmployeeEventPageMarkdown = (list) => {
  if (!list || list.length === 0) return ''
  
  const empName = mdEscape(currentEmployee.value?.name || formData.name || '-')
  const empNo = mdEscape(currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const exportTime = mdEscape(formatDateTime(new Date()))
  
  const lines = [
    `# 异动记录（当前页导出）`,
    ``,
    `- 员工：${empName}（${empNo}）`,
    `- 页码：p${employeeEventPageNum.value} / 每页：${employeeEventPageSize.value} / 本页条数：${list.length}`,
    `- 导出时间：${exportTime}`,
    ``
  ]
  
  list.forEach((ev, idx) => {
    const effectiveDate = mdEscape(ev.effectiveDate || '-')
    const eventType = mdEscape(ev.eventTypeName || getEventTypeLabel(ev.eventType) || '-')
    const evId = mdEscape(ev.id ?? '-')
    const summary = mdEscape(buildEmployeeEventSummaryText(ev))
    const createTime = mdEscape(formatDateTime(ev.createTime))
    
    lines.push(`## ${effectiveDate} · ${eventType} · #ID:${evId}`)
    lines.push(``)
    lines.push(`- 摘要：${summary}`)
    lines.push(`- 创建时间：${createTime}`)
    lines.push(``)
    lines.push(`### 变更对比（仅变更项）`)
    lines.push(``)
    lines.push(`| 字段 | 变更前 | 变更后 |`)
    lines.push(`| --- | --- | --- |`)
    
    const diffRows = buildEmployeeEventDiffRows(ev)
    const changedRows = diffRows.filter(r => r.changed)
    
    if (changedRows.length === 0) {
      lines.push(`| 无 | - | - |`)
    } else {
      changedRows.forEach(row => {
        const fieldLabel = mdEscape(row.fieldLabel)
        const beforeText = mdEscape(row.beforeText)
        const afterText = mdEscape(row.afterText)
        lines.push(`| ${fieldLabel} | ${beforeText} | ${afterText} |`)
      })
    }
    
    lines.push(``)
  })
  
  return lines.join('\n')
}

const exportEmployeeEventDetailMarkdownFile = () => {
  const ev = employeeEventDetail.value
  if (!ev) {
    ElMessage.warning('暂无可导出内容')
    return
  }
  const text = buildEmployeeEventDetailMarkdown(ev)
  const empNo = sanitizeFilename(ev.employeeNo || currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const empName = sanitizeFilename(ev.employeeName || currentEmployee.value?.name || formData.name || '-')
  const effectiveDate = sanitizeFilename(ev.effectiveDate || '-')
  const eventType = sanitizeFilename(ev.eventTypeName || getEventTypeLabel(ev.eventType) || '-')
  const filename = `${empNo}_${empName}_${effectiveDate}_${eventType}_${ev.id || 'unknown'}.md`
  downloadTextFile(filename, text)
}

const exportEmployeeEventChangedOnlyMarkdownFile = () => {
  const ev = employeeEventDetail.value
  if (!ev) {
    ElMessage.warning('暂无可导出内容')
    return
  }
  const text = buildEmployeeEventChangedOnlyMarkdown(ev)
  const empNo = sanitizeFilename(ev.employeeNo || currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const empName = sanitizeFilename(ev.employeeName || currentEmployee.value?.name || formData.name || '-')
  const effectiveDate = sanitizeFilename(ev.effectiveDate || '-')
  const eventType = sanitizeFilename(ev.eventTypeName || getEventTypeLabel(ev.eventType) || '-')
  const filename = `${empNo}_${empName}_${effectiveDate}_${eventType}_仅变更项_${ev.id || 'unknown'}.md`
  downloadTextFile(filename, text)
}

const exportEmployeeEventCurrentPageMarkdownFile = () => {
  const list = employeeEventList.value
  if (!list || list.length === 0) {
    ElMessage.warning('当前页无记录，无法导出')
    return
  }
  const text = buildEmployeeEventPageMarkdown(list)
  const empNo = sanitizeFilename(currentEmployee.value?.employeeNo || formData.employeeNo || '-')
  const empName = sanitizeFilename(currentEmployee.value?.name || formData.name || '-')
  const filename = `${empNo}_${empName}_异动记录_当前页_p${employeeEventPageNum.value}_s${employeeEventPageSize.value}.md`
  downloadTextFile(filename, text)
}

const EMPLOYEE_EVENT_TYPE_OPTIONS = [
  { value: 1, label: '入职' },
  { value: 2, label: '调岗' },
  { value: 3, label: '离职' }
]

const getEventTypeLabel = (v) => {
  const found = EMPLOYEE_EVENT_TYPE_OPTIONS.find(i => i.value === Number(v))
  return found ? found.label : (v ?? '-')
}

const loadEmployeeEvents = async (employeeId) => {
  const emptyResult = { ok: false, pageNum: null, pageSize: null, total: null }

  if (!employeeId) {
    employeeEventList.value = []
    employeeEventTotal.value = 0
    return { ...emptyResult, ok: true, total: 0 }
  }

  const currentSeq = ++employeeEventLoadSeq
  employeeEventLoading.value = true

  try {
    // 构建请求参数：分页
    const params = {
      employeeId,
      pageNum: employeeEventPageNum.value,
      pageSize: employeeEventPageSize.value
    }

    const res = await listEmployeeEvents(params)

    // 过期响应丢弃
    if (currentSeq !== employeeEventLoadSeq) return { ...emptyResult }

    if (res?.code === 200) {
      employeeEventList.value = res.data || []

      // 从响应头读取分页信息（若后端未返回，则为 null）
      const { total: hTotal, pageNum: hPageNum, pageSize: hPageSize } = readPageHeaders(res._headers)

      if (hTotal !== null && hTotal !== 0) {
        employeeEventTotal.value = hTotal
      } else {
        // 兼容：后端未分页时，total = 当前列表长度
        employeeEventTotal.value = employeeEventList.value.length
      }

      return { ok: true, pageNum: hPageNum, pageSize: hPageSize, total: hTotal }
    }

    employeeEventList.value = []
    employeeEventTotal.value = 0
    return { ...emptyResult }
  } catch (e) {
    if (currentSeq !== employeeEventLoadSeq) return { ...emptyResult }
    employeeEventList.value = []
    employeeEventTotal.value = 0
    ElMessage.error('加载异动记录失败')
    return { ...emptyResult }
  } finally {
    if (currentSeq === employeeEventLoadSeq) employeeEventLoading.value = false
  }
}

const handleEmployeeEventPageChange = (p) => {
  employeeEventPageNum.value = p
  loadEmployeeEvents(currentViewedEmployeeId.value)
}

const handleEmployeeEventSizeChange = (s) => {
  employeeEventPageSize.value = s
  employeeEventPageNum.value = 1
  loadEmployeeEvents(currentViewedEmployeeId.value)
}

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

// 唯一性校验工具：兼容身份证字段名
const pickIdCardValue = (row) => {
  const val = row?.idCardNo || row?.idCard || ''
  return String(val).trim().toUpperCase()
}

// 身份证合法性校验（仅支持 18 位二代身份证）
// 职责：格式/日期/校验位合法性，不负责 required 校验
const validateIdCard = (value) => {
  // 输入清洗
  const raw = String(value || '').trim()
  
  // 空值返回 ok:true（required 由 formRules 负责）
  if (!raw) return { ok: true, normalized: '' }
  
  // 统一规范态：全量大写（确保末位 x -> X）
  const normalized = raw.toUpperCase()
  
  // 长度校验：仅支持 18 位
  if (normalized.length !== 18) {
    return { ok: false, msg: '身份证号码必须为18位' }
  }
  
  // 格式校验：前17位数字 + 最后一位数字或X
  if (!/^\d{17}[\dX]$/.test(normalized)) {
    return { ok: false, msg: '身份证号码格式不正确' }
  }
  
  // 生日有效性校验
  const year = parseInt(normalized.substring(6, 10))
  const month = parseInt(normalized.substring(10, 12))
  const day = parseInt(normalized.substring(12, 14))
  
  // NaN 防线
  if (!Number.isFinite(year) || !Number.isFinite(month) || !Number.isFinite(day)) {
    return { ok: false, msg: '身份证号码格式不正确' }
  }
  
  // 月份范围
  if (month < 1 || month > 12) {
    return { ok: false, msg: '身份证号码中的月份无效' }
  }
  
  // 日期范围（含闰年规则）
  const daysInMonth = [31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31]
  
  // 闰年判断
  const isLeapYear = (year % 4 === 0 && year % 100 !== 0) || (year % 400 === 0)
  if (isLeapYear) daysInMonth[1] = 29
  
  if (day < 1 || day > daysInMonth[month - 1]) {
    return { ok: false, msg: '身份证号码中的日期无效' }
  }
  
  // 年份合理性（1900-当前年份）
  const currentYear = new Date().getFullYear()
  if (year < 1900 || year > currentYear) {
    return { ok: false, msg: '身份证号码中的年份无效' }
  }
  
  // 校验位算法（ISO 7064:1983.MOD 11-2）
  const weights = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]
  const checkCodes = ['1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2']
  
  let sum = 0
  for (let i = 0; i < 17; i++) {
    sum += parseInt(normalized.charAt(i)) * weights[i]
  }
  
  const expectedCheckCode = checkCodes[sum % 11]
  const actualCheckCode = normalized.charAt(17)
  
  if (actualCheckCode !== expectedCheckCode) {
    return { ok: false, msg: '身份证号码校验位错误' }
  }
  
  return { ok: true, normalized }
}

// 唯一性校验：软校验（不依赖后端一定支持字段过滤）
const checkEmployeeUnique = async (fieldKey, fieldVal, excludeEmployeeId) => {
  const val = String(fieldVal || '').trim()
  if (!val) return { unique: true, checked: true }

  try {
    const params = { pageNum: 1, pageSize: 50 }
    if (fieldKey === 'employeeNo') {
      params.employeeNo = val
    } else if (fieldKey === 'idCardNo') {
      params.idCardNo = val
      params.idCard = val // 兼容兜底
    }

    const res = await getEmployeeList(params)
    if (!res || res.code !== 200) {
      return { unique: true, checked: false }
    }

    const list = Array.isArray(res.data) ? res.data : []

    // 精确比对冲突
    for (const emp of list) {
      let match = false
      if (fieldKey === 'employeeNo') {
        match = String(emp.employeeNo || '').trim() === val
      } else if (fieldKey === 'idCardNo') {
        const empIdCard = String(emp.idCardNo || emp.idCard || '').trim()
        match = empIdCard === val
      }

      if (match && emp.id !== excludeEmployeeId) {
        return { unique: false, checked: true, conflict: emp }
      }
    }

    // 未命中冲突：判断是否覆盖全集
    const { total } = readPageHeaders(res._headers)
    if (total > 0 && total <= 50) {
      return { unique: true, checked: true }
    }

    // 数据过多或后端未过滤：无法确认
    return { unique: true, checked: false }
  } catch (e) {
    if (import.meta.env.DEV) {
      console.warn('[unique-check] failed (do not block):', e)
    }
    return { unique: true, checked: false }
  }
}

const formRules = {
  employeeNo: [
    { required: true, message: '请输入员工编号', trigger: 'blur' },
    {
      validator: async (rule, value, callback) => {
        const v = String(value || '').trim()
        if (!v) return callback()
        const r = await checkEmployeeUnique('employeeNo', v, formData.id)
        if (!r.unique) {
          callback(new Error('员工编号已存在'))
        } else {
          if (!r.checked && import.meta.env.DEV) {
            console.warn('[unique-check] employeeNo unchecked:', v)
          }
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  departmentId: [{ required: true, message: '请选择部门', trigger: 'change' }],
  positionId: [{ required: true, message: '请选择岗位', trigger: 'change' }],
  hireDate: [{ required: true, message: '请选择入职日期', trigger: 'change' }],
  employmentType: [{ required: true, message: '请选择用工类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择员工状态', trigger: 'change' }],
  idCardNo: [
    {
      validator: async (rule, value, callback) => {
        const v = String(value || '').trim()
        if (!v) return callback()
        
        // 1. 先做合法性校验（同步）
        const { ok, msg, normalized } = validateIdCard(v)
        if (!ok) {
          return callback(new Error(msg))
        }
        
        // 2. 合法性通过后，使用 normalized 做唯一性校验（异步）
        const r = await checkEmployeeUnique('idCardNo', normalized, formData.id)
        if (!r.unique) {
          callback(new Error('身份证号码已存在'))
        } else {
          if (!r.checked && import.meta.env.DEV) {
            console.warn('[unique-check] idCardNo unchecked:', normalized)
          }
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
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
      const { total: headerTotal } = readPageHeaders(res._headers)
      total.value = headerTotal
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

const getPositionStatus = (positionId) => {
  if (!positionId && positionId !== 0) return null
  const pos = positionOptions.value.find(p => p.id === positionId)
  return pos ? pos.status : null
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
  // 先按部门筛选
  let result = positionOptions.value
  if (formData.departmentId) {
    result = result.filter(pos => pos.departmentId === formData.departmentId || pos.deptId === formData.departmentId)
  }
  
  // 再按启用状态筛选（status === 1）
  result = result.filter(pos => pos.status === 1)
  
  // 编辑模式：若当前岗位已禁用，仍需包含（避免显示丢失）
  if (dialogMode.value === 'edit' && formData.positionId) {
    const currentPos = positionOptions.value.find(p => p.id === formData.positionId)
    if (currentPos && currentPos.status !== 1 && !result.find(p => p.id === currentPos.id)) {
      result.push(currentPos)
    }
  }
  
  return result
})

const filteredSearchPositionOptions = computed(() => {
  if (!searchForm.deptId) return positionOptions.value
  return positionOptions.value.filter(pos => pos.departmentId === searchForm.deptId || pos.deptId === searchForm.deptId)
})

// 异动弹窗：调入岗位选项（仅启用岗位 + 当前已选禁用岗位回显）
const enabledEventPositionOptions = computed(() => {
  let result = positionOptions.value
  
  // 按部门过滤（若已选部门）
  if (eventFormData.afterDepartmentId) {
    result = result.filter(pos => pos.departmentId === eventFormData.afterDepartmentId || pos.deptId === eventFormData.afterDepartmentId)
  }
  
  // 过滤启用岗位（status === 1）
  result = result.filter(pos => pos.status === 1)
  
  // 若当前已选岗位是禁用的，仍需包含（用于回显）
  if (eventFormData.afterPositionId) {
    const currentPos = positionOptions.value.find(p => p.id === eventFormData.afterPositionId)
    if (currentPos && currentPos.status !== 1 && !result.find(p => p.id === currentPos.id)) {
      result.push(currentPos)
    }
  }
  
  return result
})

// 格式化岗位标签：禁用岗位显示"（已禁用）"
const formatPositionLabel = (pos) => {
  if (!pos) return '-'
  return pos.status === 1 ? pos.name : `${pos.name}（已禁用）`
}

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
  // 防呆：历史脏数据可能引用不存在的岗位ID，避免 el-select 回显裸数字
  const rawPosId = row.positionId ?? null
  const posExists = rawPosId !== null && positionOptions.value?.some(p => p.id === rawPosId)
  formData.positionId = posExists ? rawPosId : null
  if (import.meta.env.DEV && rawPosId !== null && !posExists) {
    console.warn('[employee] positionId not found in positionOptions:', rawPosId, 'employeeId=', row?.id)
  }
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
  activeTab.value = 'basic'
  fillForm(row)
  dialogVisible.value = true

  // 查看模式：重置异动记录状态，但不立即加载（懒加载）
  employeeEventPageNum.value = 1
  employeeEventLoaded.value = false
  employeeEventList.value = []
  employeeEventTotal.value = 0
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
    
    // 提交前数据清洗：防止前后空格导致脏数据入库
    formData.employeeNo = String(formData.employeeNo || '').trim()
    formData.idCardNo = String(formData.idCardNo || '').trim()
    
    // 提交前兜底：先校验身份证合法性（仅对非空值）
    const rawIdCard = String(formData.idCardNo || '').trim()
    if (rawIdCard) {
      const idCardValidation = validateIdCard(rawIdCard)
      if (!idCardValidation.ok) {
        ElMessage.error(idCardValidation.msg)
        // 触发字段校验，显示红字提示
        formRef.value?.validateField?.('idCardNo')
        return
      }
      // 合法性通过，使用 normalized 值更新 formData
      formData.idCardNo = idCardValidation.normalized
    }
    
    // 提交前兜底：再次校验唯一性（防止用户不触发 blur）
    const employeeNoVal = String(formData.employeeNo || '').trim()
    const idCardVal = pickIdCardValue(formData)
    
    // 避免空身份证发送唯一性校验请求
    const [r1, r2] = await Promise.all([
      checkEmployeeUnique('employeeNo', employeeNoVal, formData.id),
      idCardVal ? checkEmployeeUnique('idCardNo', idCardVal, formData.id) : Promise.resolve({ unique: true, checked: true })
    ])
    
    if (!r1.unique) {
      ElMessage.warning('员工编号已存在')
      return
    }
    if (!r2.unique) {
      ElMessage.warning('身份证号码已存在')
      return
    }
    
    if ((!r1.checked || !r2.checked) && import.meta.env.DEV) {
      console.warn('[unique-check] submit unchecked:', { employeeNo: !r1.checked, idCardNo: !r2.checked })
    }
    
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
  employeeEventList.value = []
  employeeEventLoading.value = false
  employeeEventLoadSeq++
  employeeEventPageNum.value = 1
  employeeEventPageSize.value = 10
  employeeEventTotal.value = 0
  employeeEventLoaded.value = false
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
    
    // ✅ 若当前处于"查看员工"弹窗：异动创建成功后刷新异动记录第一页（不切换 Tab）
    if (dialogVisible.value && dialogMode.value === 'view' && currentViewedEmployeeId.value) {
      employeeEventPageNum.value = 1
      employeeEventLoaded.value = true // 标记已加载，避免切换 Tab 时重复请求
      loadEmployeeEvents(currentViewedEmployeeId.value)
    }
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

// 监听 Tab 切换：懒加载异动记录（仅在查看模式 + 切换到 events Tab 时触发）
watch(activeTab, (newTab) => {
  if (
    newTab === 'events' &&
    dialogVisible.value &&
    dialogMode.value === 'view' &&
    !employeeEventLoaded.value &&
    currentViewedEmployeeId.value
  ) {
    employeeEventLoaded.value = true
    loadEmployeeEvents(currentViewedEmployeeId.value)
  }
})

// 监听异动记录详情弹窗：绑定/解绑键盘事件
watch(employeeEventDetailVisible, (visible) => {
  if (visible) {
    // 弹窗打开时绑定键盘监听
    document.addEventListener('keydown', handleEmployeeEventDetailKeydown)
  } else {
    // 弹窗关闭时解绑键盘监听
    document.removeEventListener('keydown', handleEmployeeEventDetailKeydown)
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
  'hireDate',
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

// 组件卸载时清理键盘监听
onUnmounted(() => {
  document.removeEventListener('keydown', handleEmployeeEventDetailKeydown)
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

/* 异动记录详情弹窗 - Diff 表格行样式 */
:deep(.diff-row-changed) td {
  background-color: #fef0f0 !important;
}

:deep(.diff-row-unchanged) {
  color: #909399;
  opacity: 0.75;
}

/* 异动记录详情弹窗 - 选中行高亮 */
:deep(.el-table__row.current-row) td {
  outline: 1px solid #409eff;
  outline-offset: -1px;
}

/* ===== 异动记录详情弹窗 footer 布局修复（仅样式，不改逻辑）===== */
.event-detail-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;              /* 允许换行，避免被强行压扁 */
}

.event-detail-footer__left,
.event-detail-footer__right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;              /* 右侧按钮多时自动换行 */
}

.event-detail-footer__right {
  justify-content: flex-end;
}

.event-detail-footer__hint {
  font-size: 12px;
  color: #909399;
  margin-left: 8px;
  white-space: nowrap;          /* 关键：防止文字被压成竖排 */
}
</style>
