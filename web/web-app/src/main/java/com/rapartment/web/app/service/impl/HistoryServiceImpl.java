package com.rapartment.web.app.service.impl;

import com.rapartment.common.constant.RedisConstant;
import com.rapartment.web.app.mapper.RoomInfoMapper;
import com.rapartment.web.app.service.HistoryService;
import com.rapartment.web.app.vo.history.HistoryItemVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class HistoryServiceImpl implements HistoryService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private RoomInfoMapper roomInfoMapper;

    @Override
    public void saveHistory(Long userId, Long roomId) {
        String key = RedisConstant.APP_HISTORY_PREFIX + userId;
        stringRedisTemplate.opsForZSet().add(key, roomId.toString(), System.currentTimeMillis());
        // ZSet 天然去重：重复浏览只更新时间分数，不新增成员
        Long size = stringRedisTemplate.opsForZSet().size(key);
        if (size != null && size > RedisConstant.APP_HISTORY_MAX) {
            // 分数就是浏览时间，砍掉排名最靠前的 min(上界) 条即最旧的溢出部分
            stringRedisTemplate.opsForZSet().removeRange(key, 0, size - RedisConstant.APP_HISTORY_MAX - 1);
        }
    }

    @Override
    public List<HistoryItemVo> listHistory(Long userId) {
        Set<ZSetOperations.TypedTuple<String>> tuples = stringRedisTemplate.opsForZSet()
                .reverseRangeWithScores(RedisConstant.APP_HISTORY_PREFIX + userId, 0, -1);
        if (tuples == null || tuples.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> roomIds = tuples.stream().map(tuple -> Long.valueOf(Objects.requireNonNull(tuple.getValue()))).toList();
        Map<Long, Long> browseTimes = tuples.stream().collect(Collectors.toMap(
                tuple -> Long.valueOf(Objects.requireNonNull(tuple.getValue())),
                tuple -> Objects.requireNonNull(tuple.getScore()).longValue()));

        // in 查询不保序，回填时按 Redis 的时间倒序重排；房间已删则跳过
        Map<Long, HistoryItemVo> byRoomId = roomInfoMapper.selectHistoryItems(roomIds).stream()
                .collect(Collectors.toMap(HistoryItemVo::getRoomId, Function.identity()));
        return roomIds.stream()
                .map(byRoomId::get)
                .filter(Objects::nonNull)
                .peek(item -> item.setBrowseTime(toLocalDateTime(browseTimes.get(item.getRoomId()))))
                .toList();
    }

    private LocalDateTime toLocalDateTime(Long epochMilli) {
        return epochMilli == null ? null
                : LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMilli), ZoneId.systemDefault());
    }
}
