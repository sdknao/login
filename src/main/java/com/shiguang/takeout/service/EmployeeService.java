package com.shiguang.takeout.service;

import com.shiguang.takeout.common.BusinessException;
import com.shiguang.takeout.common.JwtUtil;
import com.shiguang.takeout.common.ResultCode;
import com.shiguang.takeout.dto.AdminLoginDTO;
import com.shiguang.takeout.dto.PasswordDTO;
import com.shiguang.takeout.entity.Employee;
import com.shiguang.takeout.mapper.EmployeeMapper;
import com.shiguang.takeout.vo.AdminLoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 管理端账号业务：登录、新增账号、改密码
 *
 * ★ 改进②（任务2）：连续登录失败锁定机制 —— 失败 5 次锁定账号 5 分钟，防爆破
 * ★ 改进③（任务3）：密码复杂度强校验 —— 8-12 位且含大小写字母、数字、特殊字符
 */
@Service
@RequiredArgsConstructor
public class EmployeeService {

    /** 新增账号时的默认密码 */
    private static final String DEFAULT_PASSWORD = "123456";

    /** ★改进②：最大失败次数 */
    private static final int MAX_FAIL = 5;
    /** ★改进②：锁定时长 5 分钟（毫秒） */
    private static final long LOCK_DURATION_MS = 5 * 60 * 1000L;
    /** ★改进②：记录每个账号的密码失败次数 */
    private static final Map<String, Integer> FAIL_COUNT = new ConcurrentHashMap<>();
    /** ★改进②：记录每个账号的锁定到期时间戳 */
    private static final Map<String, Long> LOCK_TIME = new ConcurrentHashMap<>();

    /** ★改进③：密码复杂度正则 —— 8-12 位，含小写、大写、数字、特殊字符 */
    private static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,12}$";

    private final EmployeeMapper employeeMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /**
     * 登录（★改进②：加入连续失败锁定）
     *
     * 流程：
     *   ⓪ 先检查账号是否被锁定
     *   ① 账号存在吗
     *   ② 密码对得上吗（失败则 recordFail 计数）
     *   ③ 账号被停用了吗
     *   ④ 签发令牌（登录成功后清除失败记录）
     */
    public AdminLoginVO login(AdminLoginDTO dto) {
        String username = dto.getUsername().trim();

        // ⓪★改进②：检查锁定状态
        Long lockUntil = LOCK_TIME.get(username);
        if (lockUntil != null) {
            if (System.currentTimeMillis() < lockUntil) {
                throw new BusinessException("该账号已被锁定，请5分钟后再试");
            }
            // 锁定时间已过，清理锁定和失败记录
            LOCK_TIME.remove(username);
            FAIL_COUNT.remove(username);
        }

        // ① 查账号
        Employee employee = employeeMapper.getByUsername(username);
        if (employee == null) {
            recordFail(username);
            // 账号不存在与密码错误使用同一提示和同一状态码，避免被用来枚举账号
            throw new BusinessException(ResultCode.PASSWORD_ERROR, "账号或密码错误");
        }

        // ② 校验密码
        if (!passwordEncoder.matches(dto.getPassword(), employee.getPassword())) {
            recordFail(username);
            throw new BusinessException(ResultCode.PASSWORD_ERROR, "账号或密码错误");
        }

        // ③ 校验状态
        if (employee.getStatus() != null && employee.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }

        // ④ 签发令牌。登录成功后清除该账号的失败记录
        FAIL_COUNT.remove(username);
        LOCK_TIME.remove(username);
        String token = jwtUtil.createAdminToken(employee.getId(), employee.getUsername(), employee.getName());
        return new AdminLoginVO(token, employee.getId(), employee.getUsername(), employee.getName(), employee.getRole());
    }

    /**
     * ★改进②：记录一次登录失败
     * 失败次数加 1；达到 5 次时把账号锁定 5 分钟，并清空失败计数。
     */
    private void recordFail(String username) {
        int count = FAIL_COUNT.getOrDefault(username, 0) + 1;
        FAIL_COUNT.put(username, count);
        if (count >= MAX_FAIL) {
            LOCK_TIME.put(username, System.currentTimeMillis() + LOCK_DURATION_MS);
            FAIL_COUNT.remove(username);
        }
    }

    /** 查当前登录人。返回前把密码哈希抹掉，避免跟着响应泄露出去 */
    public Employee getById(Long id) {
        Employee e = employeeMapper.getById(id);
        if (e != null) {
            e.setPassword(null);
        }
        return e;
    }

    /**
     * 带可选条件的账号列表（本次课接口2）。
     * name 模糊、status 精确，条件可空；结果逐个抹掉密码再返回。
     */
    public List<Employee> list(String name, Integer status) {
        List<Employee> employees = employeeMapper.list(name, status);
        employees.forEach(e -> e.setPassword(null));
        return employees;
    }

    /**
     * 批量停用（本次课接口3）：ids 不能为空，返回实际停用的条数。
     */
    public int batchDisable(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要停用的账号");
        }
        return employeeMapper.batchDisable(ids);
    }

    /**
     * 新增账号（★改进③：加入密码复杂度强校验）
     */
    public void save(Employee employee) {
        if (!StringUtils.hasText(employee.getUsername())) {
            throw new BusinessException("请输入登录账号");
        }
        if (!StringUtils.hasText(employee.getName())) {
            throw new BusinessException("请输入姓名");
        }
        if (employeeMapper.countByUsername(employee.getUsername().trim(), null) > 0) {
            throw new BusinessException("账号已存在，请更换");
        }

        // 前端传了密码就用它，没填才用默认密码
        String raw = StringUtils.hasText(employee.getPassword()) ? employee.getPassword() : DEFAULT_PASSWORD;

        // ★改进③：密码复杂度强校验
        if (!raw.matches(PASSWORD_REGEX)) {
            throw new BusinessException("密码必须为8-12位，且包含大小写字母、数字和特殊字符");
        }

        employee.setUsername(employee.getUsername().trim());
        employee.setPassword(passwordEncoder.encode(raw));
        employee.setRole(StringUtils.hasText(employee.getRole()) ? employee.getRole() : "EMPLOYEE");
        employee.setStatus(employee.getStatus() == null ? 1 : employee.getStatus());

        employeeMapper.insert(employee);
    }

    /**
     * 修改密码（★改进③：弱校验替换为正则强校验）
     */
    public void changePassword(Long id, PasswordDTO dto) {
        Employee employee = employeeMapper.getById(id);
        if (employee == null) {
            throw new BusinessException("账号不存在");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), employee.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        // ★改进③：原来只判断 length<6，现在换成正则强校验
        if (!dto.getNewPassword().matches(PASSWORD_REGEX)) {
            throw new BusinessException("密码必须为8-12位，且包含大小写字母、数字和特殊字符");
        }

        Employee update = new Employee();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        employeeMapper.update(update);
    }
}
