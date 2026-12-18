# 保留 ViewModel 构造函数，供 AndroidViewModelFactory 反射创建（release 混淆时必需）。
-keep class com.weclean.wechatcleaner.MainViewModel { <init>(android.app.Application); }
