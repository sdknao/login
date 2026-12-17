package com.shiguang.takeout.mapper;

import com.shiguang.takeout.entity.Employee;
import org.apache.ibatis.annotations.Param;

import java.util.List;


public interface EmployeeMapper {

    /** 按登录账号查（登录的第一步） */
    Employee getByUsername(@Param("username") String username);

    /** 按 id 查（拿到令牌后查当前登录人信息） */
    Employee getById(@Param("id") Long id);

    /** 新增账号，注册时把 BCrypt 哈希写进去 */
    int insert(Employee employee);

    /** 动态更新，只更新传了值的字段（改密码时只传 id + password） */
    int update(Employee employee);

    /** 统计同名账号数量，用于注册时的账号查重 */
    int countByUsername(@Param("username") String username, @Param("excludeId") Long excludeId);

    /** 带可选条件的列表查询：name 模糊匹配、status 精确匹配，任一条件可为空 */
    List<Employee> list(@Param("name") String name, @Param("status") Integer status);

    /** 批量停用：把给定的 id 列表 status 置为 0，返回影响行数 */
    int batchDisable(@Param("ids") List<Long> ids);
}
