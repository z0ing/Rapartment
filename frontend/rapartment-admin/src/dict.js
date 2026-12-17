// 前后端共用的字典：与 model/enums 的 code 保持一致
export const baseStatus = { 1: '正常', 0: '禁用' };
export const releaseStatus = { 1: '已发布', 0: '未发布' };
export const appointmentStatus = { 1: '待看房', 2: '已取消', 3: '已看房' };
export const leaseStatus = {
    1: '签约待确认',
    2: '已签约',
    3: '已取消',
    4: '已到期',
    5: '退租待确认',
    6: '已退租',
    7: '续约待确认'
};

export const csvToIds = (text) => (text || '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
    .map(Number);
