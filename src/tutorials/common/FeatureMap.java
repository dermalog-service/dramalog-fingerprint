package tutorials.common;

import com.dermalog.biometricpassportsdk.enums.FeatureId;
import com.dermalog.biometricpassportsdk.wrapped.DeviceFeature;

import java.util.Collection;
import java.util.HashMap;

public class FeatureMap {

    private final HashMap<FeatureId, DeviceFeature> featureMap;

    public FeatureMap(Collection<DeviceFeature> supportedFeatures){
        featureMap = new HashMap<FeatureId, DeviceFeature>();
        for (DeviceFeature supportedFeature : supportedFeatures) {
            featureMap.put(supportedFeature.getId(), supportedFeature);
        }
    }

    public DeviceFeature byFeatureId(FeatureId id){
        return featureMap.get(id);
    }

    public boolean hasFeature(FeatureId id){
        return featureMap.containsKey(id);
    }
}
