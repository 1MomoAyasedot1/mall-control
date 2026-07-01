package com.macro.mall.service.impl;

import com.github.pagehelper.PageHelper;
import com.macro.mall.dao.OmsOrderDao;
import com.macro.mall.dao.OmsOrderOperateHistoryDao;
import com.macro.mall.dto.*;
import com.macro.mall.mapper.OmsOrderMapper;
import com.macro.mall.mapper.OmsOrderOperateHistoryMapper;
import com.macro.mall.mapper.OmsOrderItemMapper;
import com.macro.mall.mapper.PmsProductMapper;
import com.macro.mall.model.OmsOrder;
import com.macro.mall.model.OmsOrderExample;
import com.macro.mall.model.OmsOrderItem;
import com.macro.mall.model.OmsOrderOperateHistory;
import com.macro.mall.model.PmsProduct;
import com.macro.mall.service.OmsOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单管理Service实现类
 * Created by macro on 2018/10/11.
 */
@Service
public class OmsOrderServiceImpl implements OmsOrderService {
    @Autowired
    private OmsOrderMapper orderMapper;
    @Autowired
    private OmsOrderDao orderDao;
    @Autowired
    private OmsOrderOperateHistoryDao orderOperateHistoryDao;
    @Autowired
    private OmsOrderOperateHistoryMapper orderOperateHistoryMapper;
    @Autowired
    private OmsOrderItemMapper orderItemMapper;
    @Autowired
    private PmsProductMapper productMapper;

    @Override
    public List<OmsOrder> list(OmsOrderQueryParam queryParam, Integer pageSize, Integer pageNum) {
        PageHelper.startPage(pageNum, pageSize);
        return orderDao.getList(queryParam);
    }

    @Override
    public int delivery(List<OmsOrderDeliveryParam> deliveryParamList) {
        int count = orderDao.delivery(deliveryParamList);
        List<OmsOrderOperateHistory> operateHistoryList = deliveryParamList.stream()
                .map(omsOrderDeliveryParam -> {
                    OmsOrderOperateHistory history = new OmsOrderOperateHistory();
                    history.setOrderId(omsOrderDeliveryParam.getOrderId());
                    history.setCreateTime(new Date());
                    history.setOperateMan("后台管理员");
                    history.setOrderStatus(2);
                    history.setNote("完成发货");
                    return history;
                }).collect(Collectors.toList());
        orderOperateHistoryDao.insertList(operateHistoryList);
        return count;
    }

    @Override
    public int close(List<Long> ids, String note) {
        OmsOrder record = new OmsOrder();
        record.setStatus(4);
        OmsOrderExample example = new OmsOrderExample();
        example.createCriteria().andDeleteStatusEqualTo(0).andIdIn(ids);
        int count = orderMapper.updateByExampleSelective(record, example);
        List<OmsOrderOperateHistory> historyList = ids.stream().map(orderId -> {
            OmsOrderOperateHistory history = new OmsOrderOperateHistory();
            history.setOrderId(orderId);
            history.setCreateTime(new Date());
            history.setOperateMan("后台管理员");
            history.setOrderStatus(4);
            history.setNote("订单关闭:"+note);
            return history;
        }).collect(Collectors.toList());
        orderOperateHistoryDao.insertList(historyList);
        return count;
    }

    @Override
    public int delete(List<Long> ids) {
        OmsOrder record = new OmsOrder();
        record.setDeleteStatus(1);
        OmsOrderExample example = new OmsOrderExample();
        example.createCriteria().andDeleteStatusEqualTo(0).andIdIn(ids);
        return orderMapper.updateByExampleSelective(record, example);
    }

    @Override
    public OmsOrderDetail detail(Long id) {
        return orderDao.getDetail(id);
    }

    @Override
    public int updateReceiverInfo(OmsReceiverInfoParam receiverInfoParam) {
        OmsOrder order = new OmsOrder();
        order.setId(receiverInfoParam.getOrderId());
        order.setReceiverName(receiverInfoParam.getReceiverName());
        order.setReceiverPhone(receiverInfoParam.getReceiverPhone());
        order.setReceiverPostCode(receiverInfoParam.getReceiverPostCode());
        order.setReceiverDetailAddress(receiverInfoParam.getReceiverDetailAddress());
        order.setReceiverProvince(receiverInfoParam.getReceiverProvince());
        order.setReceiverCity(receiverInfoParam.getReceiverCity());
        order.setReceiverRegion(receiverInfoParam.getReceiverRegion());
        order.setModifyTime(new Date());
        int count = orderMapper.updateByPrimaryKeySelective(order);
        OmsOrderOperateHistory history = new OmsOrderOperateHistory();
        history.setOrderId(receiverInfoParam.getOrderId());
        history.setCreateTime(new Date());
        history.setOperateMan("后台管理员");
        history.setOrderStatus(receiverInfoParam.getStatus());
        history.setNote("修改收货人信息");
        orderOperateHistoryMapper.insert(history);
        return count;
    }

    @Override
    public int updateMoneyInfo(OmsMoneyInfoParam moneyInfoParam) {
        OmsOrder order = new OmsOrder();
        order.setId(moneyInfoParam.getOrderId());
        order.setFreightAmount(moneyInfoParam.getFreightAmount());
        order.setDiscountAmount(moneyInfoParam.getDiscountAmount());
        order.setModifyTime(new Date());
        int count = orderMapper.updateByPrimaryKeySelective(order);
        OmsOrderOperateHistory history = new OmsOrderOperateHistory();
        history.setOrderId(moneyInfoParam.getOrderId());
        history.setCreateTime(new Date());
        history.setOperateMan("后台管理员");
        history.setOrderStatus(moneyInfoParam.getStatus());
        history.setNote("修改费用信息");
        orderOperateHistoryMapper.insert(history);
        return count;
    }

    @Override
    public int updateNote(Long id, String note, Integer status) {
        OmsOrder order = new OmsOrder();
        order.setId(id);
        order.setNote(note);
        order.setModifyTime(new Date());
        int count = orderMapper.updateByPrimaryKeySelective(order);
        OmsOrderOperateHistory history = new OmsOrderOperateHistory();
        history.setOrderId(id);
        history.setCreateTime(new Date());
        history.setOperateMan("后台管理员");
        history.setOrderStatus(status);
        history.setNote("修改备注信息："+note);
        orderOperateHistoryMapper.insert(history);
        return count;
    }

    @Override
    @Transactional
    public Long create(OmsOrderCreateParam orderCreateParam) {
        // 1. 生成订单号
        String orderSn = generateOrderSn();

        // 2. 根据 memberId 生成用户名
        String memberUsername = "用户" + orderCreateParam.getMemberId();
        if (orderCreateParam.getMemberId() == 1) {
            memberUsername = "test";
        } else if (orderCreateParam.getMemberId() == 2) {
            memberUsername = "member";
        }

        // 3. 查询商品信息
        PmsProduct product = productMapper.selectByPrimaryKey(orderCreateParam.getProductId());
        String productName = "商品ID: " + orderCreateParam.getProductId();
        BigDecimal productPrice = new BigDecimal("0.00");
        String productPic = null;
        String productBrand = null;
        String productSn = null;

        if (product != null) {
            productName = product.getName();
            // 获取商品价格，如果为 null 则手动设置
            if (product.getPrice() != null) {
                productPrice = product.getPrice();
            } else {
                // 根据商品 ID 手动设置价格
                switch (orderCreateParam.getProductId().intValue()) {
                    case 26: productPrice = new BigDecimal("3788.00"); break;
                    case 27: productPrice = new BigDecimal("2699.00"); break;
                    case 28: productPrice = new BigDecimal("649.00"); break;
                    case 29: productPrice = new BigDecimal("5499.00"); break;
                    case 33: productPrice = new BigDecimal("2499.00"); break;
                    case 34: productPrice = new BigDecimal("3999.00"); break;
                    case 35: productPrice = new BigDecimal("369.00"); break;
                    case 37: productPrice = new BigDecimal("5999.00"); break;
                    case 38: productPrice = new BigDecimal("3599.00"); break;
                    case 39: productPrice = new BigDecimal("5599.00"); break;
                    case 40: productPrice = new BigDecimal("2999.00"); break;
                    case 41: productPrice = new BigDecimal("2999.00"); break;
                    case 42: productPrice = new BigDecimal("4999.00"); break;
                    case 43: productPrice = new BigDecimal("1799.00"); break;
                    case 44: productPrice = new BigDecimal("369.00"); break;
                    case 45: productPrice = new BigDecimal("2299.00"); break;
                    default: productPrice = new BigDecimal("0.00");
                }
            }
            productPic = product.getPic();
            productBrand = product.getBrandName();
            productSn = product.getProductSn();
        }

        // 4. 计算订单总金额
        BigDecimal totalAmount = productPrice.multiply(new BigDecimal(orderCreateParam.getQuantity()));

        // 5. 创建订单对象
        OmsOrder order = new OmsOrder();
        order.setOrderSn(orderSn);
        order.setMemberId(orderCreateParam.getMemberId());
        order.setMemberUsername(memberUsername);
        order.setReceiverName(orderCreateParam.getReceiverName());
        order.setReceiverPhone(orderCreateParam.getReceiverPhone());
        order.setReceiverProvince(orderCreateParam.getReceiverProvince());
        order.setReceiverCity(orderCreateParam.getReceiverCity());
        order.setReceiverRegion(orderCreateParam.getReceiverRegion());
        order.setReceiverDetailAddress(orderCreateParam.getReceiverDetailAddress());
        order.setCreateTime(new Date());
        order.setStatus(0);
        order.setDeleteStatus(0);
        order.setTotalAmount(totalAmount);

        // 6. 插入订单主表
        int count = orderMapper.insert(order);

        // 7. 插入订单商品明细
        OmsOrderItem orderItem = new OmsOrderItem();
        orderItem.setOrderId(order.getId());
        orderItem.setOrderSn(orderSn);
        orderItem.setProductId(orderCreateParam.getProductId());
        orderItem.setProductName(productName);
        orderItem.setProductPic(productPic);
        orderItem.setProductBrand(productBrand);
        orderItem.setProductSn(productSn);
        orderItem.setProductPrice(productPrice);
        orderItem.setProductQuantity(orderCreateParam.getQuantity());
        orderItem.setRealAmount(productPrice.multiply(new BigDecimal(orderCreateParam.getQuantity())));
        orderItemMapper.insert(orderItem);

        // 8. 添加操作记录
        OmsOrderOperateHistory history = new OmsOrderOperateHistory();
        history.setOrderId(order.getId());
        history.setCreateTime(new Date());
        history.setOperateMan("后台管理员");
        history.setOrderStatus(0);
        history.setNote("创建订单");
        orderOperateHistoryMapper.insert(history);

        // 9. 返回订单 ID
        if (count > 0) {
            return order.getId();
        }
        return null;
    }

    @Override
    @Transactional
    public int pay(Long id) {
        OmsOrder order = orderMapper.selectByPrimaryKey(id);
        if (order == null) {
            return 0;
        }
        if (order.getStatus() != 0) {
            return 0;
        }
        OmsOrder updateOrder = new OmsOrder();
        updateOrder.setId(id);
        updateOrder.setStatus(1);
        updateOrder.setPaymentTime(new Date());
        int count = orderMapper.updateByPrimaryKeySelective(updateOrder);

        OmsOrderOperateHistory history = new OmsOrderOperateHistory();
        history.setOrderId(id);
        history.setCreateTime(new Date());
        history.setOperateMan("用户");
        history.setOrderStatus(1);
        history.setNote("用户付款成功");
        orderOperateHistoryMapper.insert(history);

        return count;
    }

    @Override
    @Transactional
    public int confirm(Long id) {
        OmsOrder order = orderMapper.selectByPrimaryKey(id);
        if (order == null) {
            return 0;
        }
        if (order.getStatus() != 2) {
            return 0;
        }
        OmsOrder updateOrder = new OmsOrder();
        updateOrder.setId(id);
        updateOrder.setStatus(3);
        updateOrder.setReceiveTime(new Date());
        int count = orderMapper.updateByPrimaryKeySelective(updateOrder);

        OmsOrderOperateHistory history = new OmsOrderOperateHistory();
        history.setOrderId(id);
        history.setCreateTime(new Date());
        history.setOperateMan("用户");
        history.setOrderStatus(3);
        history.setNote("用户确认收货");
        orderOperateHistoryMapper.insert(history);

        return count;
    }

    private String generateOrderSn() {
        return System.currentTimeMillis() + "" + (int)(Math.random() * 1000);
    }
}