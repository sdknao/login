package com.shiguang.takeout.controller;

import com.shiguang.takeout.common.Result;
import com.shiguang.takeout.entity.Employee;
import com.shiguang.takeout.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端账号创建接口
 *
 * 这就是管理端的「注册」入口：由已登录的管理员在后台新增一个员工账号。
 * 和用户端的自助注册不同 —— 管理端不允许自己注册自己，
 * 只能由已有管理员开通，这是权限上的基本要求。
 *
 * 这个接口需要令牌（不在 excludePathPatterns 里），
 * 所以它也顺带演示了「带令牌才能调用受保护接口」。
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    /**
     * 新增员工账号
     *
     * 请求体示例：
     * {
     *   "username": "wangwu",
     *   "password": "123456",
     *   "name": "王五",
     *   "phone": "13800000002",
     *   "role": "EMPLOYEE"
     * }
     */
    @PostMapping("/employee")
    public Result<Void> save(@RequestBody Employee employee) {
        employeeService.save(employee);
        return Result.success("账号创建成功", null);
    }

    /**
     * 根据 ID 查询账号信息（本次课新增：请求账号信息）
     *
     * GET /admin/employee/3
     *
     * 老师强调的两点：
     * ① 用 @PathVariable 接收路径里的 id；
     * ② 结果统一用 Result 包裹（成功 code=200），不直接返回 Employee 对象。
     * 密码由 Service 层的 getById 抹成 null，不会泄露给前端。
     * 该接口在 /admin/** 下，需要带 token 才能访问。
     */
    @GetMapping({"/employee/{id}", "/employees/{id}"})
    public Result<Employee> getById(@PathVariable Long id) {
        Employee employee = employeeService.getById(id);
        return Result.success(employee);
    }

    /**
     * 带可选条件的账号列表（本次课接口2）
     *
     * GET /admin/employees?name=&status=
     * require = false：name / status 都可以不传，不传就不作为查询条件。
     * 四种组合（都不传 / 只 name / 只 status / 都传）都由 XML 的 <where><if> 覆盖。
     */
    @GetMapping({"/employee", "/employees"})
    public Result<List<Employee>> list(@RequestParam(required = false) String name,
                                       @RequestParam(required = false) Integer status) {
        return Result.success(employeeService.list(name, status));
    }

    /**
     * 批量停用（本次课接口3）
     *
     * PUT /admin/employees/disable
     * 请求体是 id 列表，如 [3, 4]，用 @RequestBody 接收。
     */
    @PutMapping({"/employee/disable", "/employees/disable"})
    public Result<Void> batchDisable(@RequestBody List<Long> ids) {
        int count = employeeService.batchDisable(ids);
        return Result.success("已停用 " + count + " 个账号", null);
    }
}
