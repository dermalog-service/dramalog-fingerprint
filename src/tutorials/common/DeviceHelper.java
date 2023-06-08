package tutorials.common;

import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.enums.DeviceId;
import com.dermalog.biometricpassportsdk.enums.DeviceIdClass;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.DeviceInfo;
import com.dermalog.biometricpassportsdk.wrapped.arguments.EventArgument;

import java.util.Arrays;
import java.util.List;

public class DeviceHelper {
    private static final List<DeviceId> rollDevices = Arrays.asList(DeviceId.LF10, DeviceId.ZF10, DeviceId.TF10, DeviceId.PALM3, DeviceId.VF1, DeviceId.ZF2, DeviceId.MF10);

    public static Device openFirstFingerprintDevice(BiometricPassportSdk sdk) throws BiometricPassportException {
        List<DeviceIdClass> classes = Arrays.asList(new DeviceIdClass[]{DeviceIdClass.CLASS_1PRINT, DeviceIdClass.CLASS_2PRINT, DeviceIdClass.CLASS_4PRINT, DeviceIdClass.CLASS_4PRINT_DOCUMENT, DeviceIdClass.CLASS_PALM});
        return findDeviceByClass(sdk, classes);
    }

    public static Device openFirstMultiprintDevice(BiometricPassportSdk sdk) throws BiometricPassportException {
        List<DeviceIdClass> classes = Arrays.asList(new DeviceIdClass[]{DeviceIdClass.CLASS_2PRINT, DeviceIdClass.CLASS_4PRINT, DeviceIdClass.CLASS_4PRINT_DOCUMENT, DeviceIdClass.CLASS_PALM});
        return findDeviceByClass(sdk, classes);
    }

    public static Device openFirstDeviceWithSignatureFeature(BiometricPassportSdk sdk) throws BiometricPassportException {
        return findDeviceByDeviceId(sdk, Arrays.asList(DeviceId.LF10, DeviceId.VF1));
    }

    public static Device openFirstRollFingerDevice(BiometricPassportSdk sdk) throws BiometricPassportException {
        return findDeviceByDeviceId(sdk, rollDevices);
    }

    public static Device openFirstDeviceWithDocumentClass(BiometricPassportSdk sdk) throws BiometricPassportException {
        List<DeviceIdClass> classes = Arrays.asList(new DeviceIdClass[]{DeviceIdClass.CLASS_DOCUMENT, DeviceIdClass.CLASS_4PRINT_DOCUMENT});
        return findDeviceByClass(sdk, classes);
    }

    private static Device findDeviceByClass(BiometricPassportSdk sdk, List<DeviceIdClass> classes) throws BiometricPassportException {
        for (DeviceInfo deviceInfo : sdk.enumerateDevices(DeviceId.ALL)) {
            if (classes.contains(deviceInfo.getDeviceTypeInfo().getDeviceIdClass())) {
                return new Device(deviceInfo);
            }
        }
        return null;
    }

    private static Device findDeviceByDeviceId(BiometricPassportSdk sdk, List<DeviceId> filter) throws BiometricPassportException {
        DeviceInfo[] deviceInfos = sdk.enumerateDevices(DeviceId.ALL);
        for (DeviceInfo deviceInfo : deviceInfos) {
            if (filter.contains(deviceInfo.getDeviceTypeInfo().getDeviceId())) {
                return new Device(deviceInfo);
            }
        }
        return null;
    }


    public static <T extends EventArgument, C extends Class<T>> T findArgumentByClass(DeviceCallbackEventArgument args, C clazz) {
        for (EventArgument eventArgument : args.getArguments()) {
            if (clazz.equals(eventArgument.getClass())) {
                return (T) eventArgument;
            }
        }
        return null;
    }
}
