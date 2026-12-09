package org.firstinspires.ftc.teamcode.Subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.seattlesolvers.solverslib.command.SubsystemBase;

public class FlowerSubsystem extends SubsystemBase {
    public Servo leftFlower;
    public Servo rightFlower;
    public FlowerSubsystem(HardwareMap hMap) {
        leftFlower = hMap.get(Servo.class, "LeftFlower");
        rightFlower = hMap.get(Servo.class, "RightFlower");
    }
    public void up() {
        leftFlower.setPosition(0.155);
        rightFlower.setPosition(0.845);

    }
    public void down() {
        leftFlower.setPosition(0.9);
        rightFlower.setPosition(0.1);

    }
}

