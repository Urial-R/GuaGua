package com.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.annotation.AutoLog;
import com.library.annotation.RequireRole;
import com.library.common.BusinessException;
import com.library.common.Result;
import com.library.entity.*;
import com.library.mapper.*;
import com.library.util.BCryptUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequireRole({"super", "normal"})
public class AdminController {

    @Autowired
    private SystemConfigMapper systemConfigMapper;

    @Autowired
    private OperationLogMapper operationLogMapper;

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private StudentMapper studentMapper;

    @GetMapping("/students/list")
    @RequireRole({"super", "normal"})
    public Result<List<Student>> studentList() {
        List<Student> list = studentMapper.selectList(null);
        list.forEach(s -> s.setPassword(null));
        return Result.ok(list);
    }

    @GetMapping("/config")
    @RequireRole({"super"})
    public Result<List<SystemConfig>> config() {
        return Result.ok(systemConfigMapper.selectList(null));
    }

    @AutoLog(action = "修改系统配置", targetType = "system_config")
    @PutMapping("/config/{key}")
    @RequireRole({"super"})
    public Result<?> updateConfig(@PathVariable String key, @RequestBody Map<String, String> body) {
        SystemConfig config = systemConfigMapper.selectOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, key));
        if (config != null) {
            config.setConfigValue(body.get("configValue"));
            systemConfigMapper.updateById(config);
        }
        return Result.ok();
    }

    @GetMapping("/logs")
    public Result<List<OperationLog>> logs(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        Page<OperationLog> p = operationLogMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<OperationLog>().orderByDesc(OperationLog::getCreateTime));
        return Result.ok(p.getRecords());
    }

    @GetMapping("/admins")
    @RequireRole({"super"})
    public Result<List<Admin>> admins() {
        List<Admin> list = adminMapper.selectList(null);
        list.forEach(a -> a.setPassword(null));
        return Result.ok(list);
    }

    @AutoLog(action = "添加管理员", targetType = "admin")
    @PostMapping("/admins")
    @RequireRole({"super"})
    public Result<?> addAdmin(@RequestBody Admin admin) {
        admin.setPassword(BCryptUtil.encode(admin.getPassword()));
        adminMapper.insert(admin);
        return Result.ok();
    }

    @AutoLog(action = "删除管理员", targetType = "admin")
    @DeleteMapping("/admins/{id}")
    @RequireRole({"super"})
    public Result<?> deleteAdmin(HttpServletRequest request, @PathVariable Long id) {
        Long currentAdminId = (Long) request.getAttribute("userId");
        if (currentAdminId.equals(id)) throw new BusinessException("不能删除自己的账号");
        adminMapper.deleteById(id);
        return Result.ok();
    }

    @AutoLog(action = "批量导入学生", targetType = "student")
    @PostMapping("/student/batch-import")
    @RequireRole({"super"})
    public Result<?> batchImportStudents(@RequestParam MultipartFile file) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int count = 0;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 3) {
                    Student s = new Student();
                    s.setStudentNo(parts[0].trim());
                    s.setName(parts[1].trim());
                    s.setPassword(BCryptUtil.encode(parts[2].trim()));
                    s.setPhone(parts.length > 3 ? parts[3].trim() : null);
                    s.setEmail(parts.length > 4 ? parts[4].trim() : null);
                    s.setStatus("normal");
                    s.setMaxReserveCount(3);
                    s.setCreditScore(100);
                    studentMapper.insert(s);
                    count++;
                }
            }
            return Result.ok("成功导入" + count + "名学生");
        } catch (Exception e) {
            throw new BusinessException("导入失败: " + e.getMessage());
        }
    }

    @GetMapping("/student/import-template")
    @RequireRole({"super"})
    public Result<String> importTemplate(HttpServletRequest request) {
        return Result.ok("学号,姓名,密码,手机,邮箱\n20240001,张三,123456,13900000001,zhang@lib.edu");
    }

    @AutoLog(action = "封禁/解封学生", targetType = "student")
    @PostMapping("/student/{id}/ban")
    @RequireRole({"super"})
    public Result<?> banStudent(@PathVariable Long id) {
        Student s = studentMapper.selectById(id);
        if (s != null) {
            s.setStatus("banned".equals(s.getStatus()) ? "normal" : "banned");
            studentMapper.updateById(s);
        }
        return Result.ok();
    }

    @AutoLog(action = "调整学生信用分", targetType = "student")
    @PutMapping("/student/{id}/credit")
    @RequireRole({"super"})
    public Result<?> updateCredit(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Student s = studentMapper.selectById(id);
        if (s != null) {
            s.setCreditScore(body.get("creditScore"));
            studentMapper.updateById(s);
        }
        return Result.ok();
    }
}
