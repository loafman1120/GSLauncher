package top.loafman.GSLauncher;

/** 由 Dhizuku UserService 加载到 DeviceOwner 进程中执行的 AIDL 接口 */
interface IAdminService {
    /** 以 Owner 身份开启无障碍：ownerComponent=Dhizuku 的 admin 组件, serviceComponent=本应用无障碍服务 */
    boolean enableAccessibility(String ownerComponent, String serviceComponent);
}
