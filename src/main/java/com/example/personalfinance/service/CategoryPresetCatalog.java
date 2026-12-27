package com.example.personalfinance.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class CategoryPresetCatalog {

    private static final Set<String> RECOMMENDED = Set.of(
            idFor("INCOME", "工资"),
            idFor("INCOME", "工作奖金"),
            idFor("INCOME", "兼职收入"),
            idFor("EXPENSE", "餐饮"),
            idFor("EXPENSE", "食材采购"),
            idFor("EXPENSE", "公交地铁"),
            idFor("EXPENSE", "房租"),
            idFor("EXPENSE", "水费"),
            idFor("EXPENSE", "电费"),
            idFor("EXPENSE", "日用品"),
            idFor("EXPENSE", "手机话费"),
            idFor("EXPENSE", "衣服"),
            idFor("EXPENSE", "药品"),
            idFor("EXPENSE", "运动健身"),
            idFor("EXPENSE", "礼物")
    );

    private final List<Group> groups;
    private final Map<String, Preset> presetsById;

    public CategoryPresetCatalog() {
        List<Group> catalogGroups = new ArrayList<>();
        Map<String, Preset> catalogPresets = new LinkedHashMap<>();

        addGroup(catalogGroups, catalogPresets, "food", "餐饮食品", "EXPENSE",
                "餐饮", "早餐", "午餐", "晚餐", "夜宵", "零食", "水果",
                "饮料", "咖啡茶饮", "聚餐", "食材采购");

        addGroup(catalogGroups, catalogPresets, "home", "居家日用", "EXPENSE",
                "房租", "物业费", "水费", "电费", "燃气费", "取暖费",
                "日用品", "清洁用品", "家具", "家电", "房屋维修", "家居装饰");

        addGroup(catalogGroups, catalogPresets, "transport", "交通出行", "EXPENSE",
                "公交地铁", "出租网约车", "共享单车", "长途汽车", "火车高铁",
                "飞机票", "自驾油费", "车辆充电", "停车费", "高速通行费");

        addGroup(catalogGroups, catalogPresets, "personal", "服饰个护", "EXPENSE",
                "衣服", "鞋靴", "箱包", "配饰", "护肤品", "彩妆",
                "洗护用品", "理发", "美甲美睫", "服装修补");

        addGroup(catalogGroups, catalogPresets, "digital", "通信数码", "EXPENSE",
                "手机话费", "家庭宽带", "手机购置", "电脑购置",
                "数码配件", "数码维修", "云存储", "工具软件订阅");

        addGroup(catalogGroups, catalogPresets, "health", "医疗健康", "EXPENSE",
                "挂号诊疗", "药品", "体检", "牙科", "验光配镜",
                "医疗器械", "康复理疗", "心理咨询", "疫苗", "保健品");

        addGroup(catalogGroups, catalogPresets, "education", "学习成长", "EXPENSE",
                "图书", "文具", "培训课程", "考试报名", "学费",
                "学术资料", "打印复印", "教育托管");

        addGroup(catalogGroups, catalogPresets, "leisure", "娱乐社交", "EXPENSE",
                "电影演出", "游戏充值", "影音会员", "运动健身", "景点门票",
                "游乐体验", "棋牌桌游", "礼物", "婚庆礼金", "公益捐赠");

        addGroup(catalogGroups, catalogPresets, "family", "家庭与宠物", "EXPENSE",
                "儿童玩具", "婴幼儿奶粉", "纸尿裤", "养老照护",
                "家政服务", "宠物食品", "宠物医疗", "宠物用品");

        addGroup(catalogGroups, catalogPresets, "travel", "旅行住宿", "EXPENSE",
                "酒店民宿", "旅游团费", "签证证件",
                "旅行租车", "行李托运", "导游讲解");

        addGroup(catalogGroups, catalogPresets, "finance", "金融保险", "EXPENSE",
                "银行手续费", "贷款利息", "信用卡年费",
                "税费", "人身保险", "住房保险");

        addGroup(catalogGroups, catalogPresets, "car", "车辆养护", "EXPENSE",
                "车辆保养", "车辆维修", "车辆年检",
                "车险", "洗车美容", "汽车配件");

        addGroup(catalogGroups, catalogPresets, "salary", "工资与劳动", "INCOME",
                "工资", "工作奖金", "加班费", "岗位津贴",
                "兼职收入", "劳务报酬", "稿费", "竞赛奖金");

        addGroup(catalogGroups, catalogPresets, "business", "经营与资产收益", "INCOME",
                "经营收入", "租金收入", "存款利息",
                "理财收益", "股息分红", "版权收入");

        addGroup(catalogGroups, catalogPresets, "other-income", "其他收入", "INCOME",
                "奖学金", "助学金", "社会补助",
                "礼金红包", "中奖收入", "其他收入");

        this.groups = List.copyOf(catalogGroups);
        this.presetsById = Collections.unmodifiableMap(catalogPresets);

        if (!catalogPresets.keySet().containsAll(RECOMMENDED)) {
            throw new IllegalStateException("常用推荐包含未定义的分类");
        }
    }

    private static void addGroup(List<Group> groups, Map<String, Preset> presets,
                                 String key, String title,
                                 String type, String... names) {
        List<Preset> items = new ArrayList<>();

        for (String name : names) {
            if (name.isBlank() || name.length() > 50) {
                throw new IllegalStateException("预置分类名称不合法");
            }

            String id = idFor(type, name);
            Preset item = new Preset(id, name, type, RECOMMENDED.contains(id));

            if (presets.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("预置分类重复：" + id);
            }

            items.add(item);
        }

        groups.add(new Group(key, title, type, List.copyOf(items)));
    }

    public static String idFor(String type, String name) {
        return type + "|" + name;
    }

    public List<Group> getGroups() {
        return groups;
    }

    public int size() {
        return presetsById.size();
    }

    public Preset findById(String id) {
        return id == null ? null : presetsById.get(id);
    }

    public static final class Group {
        private final String key;
        private final String title;
        private final String type;
        private final List<Preset> items;

        private Group(String key, String title, String type, List<Preset> items) {
            this.key = key;
            this.title = title;
            this.type = type;
            this.items = items;
        }

        public String getKey() { return key; }
        public String getTitle() { return title; }
        public String getType() { return type; }
        public List<Preset> getItems() { return items; }
    }

    public static final class Preset {
        private final String id;
        private final String name;
        private final String type;
        private final boolean recommended;

        private Preset(String id, String name, String type, boolean recommended) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.recommended = recommended;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public String getType() { return type; }
        public boolean isRecommended() { return recommended; }
    }
}