package com.rapartment.util;

import java.util.*;

public class JavaSeDrill {

    // T1 计数：统计每个 id 出现的次数（ids 可能含重复，怎么处理你定，注释写一句理由）
    public static Map<Long, Integer> countIds(List<Long> ids) {
        Map<Long, Integer> countMap = new HashMap<>();
        for (Long id : ids) {
            Integer currentCount = countMap.get(id);
            if(currentCount == null) countMap.put(id, 1);
            else countMap.put(id, currentCount + 1); //如果已存在的id,map的values计数+1
        }
        return countMap;
    }

    // T2 去重：按 name 去重，保留先出现的，结果保持原顺序
    public static List<PaymentTypeSample> distinctByName(List<PaymentTypeSample> list) {
        Set<String> juSet = new HashSet<>();
        List<PaymentTypeSample> result = new LinkedList<>();
        for (PaymentTypeSample paymentTypeSample : list) {
            if(paymentTypeSample == null) continue;
            String name = paymentTypeSample.name;
            if(juSet.add(name)) result.add(paymentTypeSample);
        }
        return result;

    }

    // T3 分组：按 apartmentId 把房间分组
    public static Map<Long, List<RoomSample>> groupByApartment(List<RoomSample> rooms) {
        Map<Long, List<RoomSample>> result = new HashMap<>();
        for (RoomSample room : rooms) {
            Long apartmentId = room.apartmentId;
            List<RoomSample> apartmentRooms = result.get(apartmentId);
            if (apartmentRooms == null) {
                apartmentRooms = new ArrayList<>();
                result.put(apartmentId,apartmentRooms);
            }
            apartmentRooms.add(room); //返回null时，新建列表，并与对应的id在Map中绑定；到这一步无论列表是否为空，都在列表加入当前的room；又因为id与列表引用在Map中绑定了，故Map中的列表也会加入当前的room

        }
        return result;
    }

    // 样例 POJO 直接写成静态内部类
    static class PaymentTypeSample { Long id; String name; }
    static class RoomSample { Long id; Long apartmentId; }
}