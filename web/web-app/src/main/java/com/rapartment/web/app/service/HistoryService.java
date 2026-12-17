package com.rapartment.web.app.service;

import com.rapartment.web.app.vo.history.HistoryItemVo;

import java.util.List;

public interface HistoryService {

    void saveHistory(Long userId, Long roomId);

    List<HistoryItemVo> listHistory(Long userId);
}
