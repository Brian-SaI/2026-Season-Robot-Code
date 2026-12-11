package org.firstinspires.ftc.teamcode.Subsystems;

import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.hardware.HardwareMap;

import java.util.List;

public class LynxController {

    List<LynxModule> allModules;

    public LynxController(HardwareMap hardwareMap) {
        allModules = hardwareMap.getAll(LynxModule.class);
    }

    public void clearCache() {
        for(LynxModule module : allModules) {
            module.clearBulkCache();
        }
    }

    public void enableAutoBulkCaching() {
        for(LynxModule module : allModules) {
            module.setBulkCachingMode(LynxModule.BulkCachingMode.AUTO);
        }
    }

    public void enableManualBulkCaching() {
        for(LynxModule module : allModules) {
            module.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);
        }
    }

    public void disableAutoBulkCaching() {
        for(LynxModule module : allModules) {
            module.setBulkCachingMode(LynxModule.BulkCachingMode.OFF);
        }
    }
}
