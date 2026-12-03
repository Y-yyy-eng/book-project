package edu.campus.menu.book.mapper;

import edu.campus.menu.book.entity.Order;
import edu.campus.menu.book.entity.OrderItem;
import edu.campus.menu.book.entity.OrderQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderMapper
{
    List<Order> selectPage(@Param("q")OrderQuery q,@Param("offset") int offset,@Param("limit") int limit);
    long countPage(@Param("q") OrderQuery q);
    Order selectById(@Param("id") Long id);
    List<OrderItem> selectItems(@Param("orderId") Long orderId);
    int cancel(@Param("id") Long id);
    int transition(@Param("id") Long id, @Param("from") String from, @Param("to") String to);

    //仅取消待支付订单（超时取消用，避免误伤已支付订单）
    int cancelPending(@Param("id") Long id);

    //回写自增主键
    int insertOrder(Order order);

    //批量写明细
    int insertItems(@Param("orderId") Long orderId, @Param("items") List<OrderItem> items);

    //用户侧分页（必须带 user_id 过滤，否则会越权看到别人的订单）
    List<Order> selectByUser(@Param("userId") Integer userId, @Param("q") OrderQuery q,
                             @Param("offset") int offset, @Param("limit") int limit);
    long countByUser(@Param("userId") Integer userId, @Param("q") OrderQuery q);

    //超时未支付的订单ID
    List<Long> selectExpiredIds(@Param("limit") int limit);
}
