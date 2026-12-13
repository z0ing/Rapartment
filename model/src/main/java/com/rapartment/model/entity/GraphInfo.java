package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.ItemType;
import lombok.Data;

@Data
@TableName("graph_info")
public class GraphInfo extends BaseEntity {
    private String name;
    /** 多态归属：1=公寓图，2=房间图，配合 itemId 定位宿主 */
    private ItemType itemType;
    private Long itemId;
    private String url;
}
