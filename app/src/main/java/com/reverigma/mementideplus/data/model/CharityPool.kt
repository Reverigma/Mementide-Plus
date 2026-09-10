package com.reverigma.mementideplus.data.model

/**
 * 公益机构池（平台B）：预设10家民政部注册的公募基金会。
 * 创建契约时随机抽2个展示给用户（仅名称）；失败时系统从2个中随机选1个执行捐款。
 * 用户不可指定、不可更换。
 */
data class Charity(val id: String, val name: String)

val CHARITY_POOL = listOf(
    Charity("cydff", "中国青少年发展基金会"),
    Charity("cpwf", "中国扶贫基金会"),
    Charity("cccaf", "中华少年儿童慈善救助基金会"),
    Charity("cgccf", "中国绿色碳汇基金会"),
    Charity("cdpf", "中国残疾人福利基金会"),
    Charity("cwdf", "中国妇女发展基金会"),
    Charity("crcf", "中国红十字基金会"),
    Charity("csaf", "中华社会救助基金会"),
    Charity("cgstf", "中国光华科技基金会"),
    Charity("csvf", "中国志愿服务基金会")
)
