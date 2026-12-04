
package com.bloodlink.bloodlink_backend.util;

import com.bloodlink.bloodlink_backend.Enum.BloodGroup;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class BloodCompatibilityUtil {

    private static final Map<BloodGroup, Set<BloodGroup>> COMPATIBILITY =
            Map.of(
                    BloodGroup.O_NEGATIVE,
                    EnumSet.allOf(BloodGroup.class),

                    BloodGroup.O_POSITIVE,
                    EnumSet.of(
                            BloodGroup.O_POSITIVE,
                            BloodGroup.A_POSITIVE,
                            BloodGroup.B_POSITIVE,
                            BloodGroup.AB_POSITIVE
                    ),

                    BloodGroup.A_NEGATIVE,
                    EnumSet.of(
                            BloodGroup.A_NEGATIVE,
                            BloodGroup.A_POSITIVE,
                            BloodGroup.AB_NEGATIVE,
                            BloodGroup.AB_POSITIVE
                    ),

                    BloodGroup.A_POSITIVE,
                    EnumSet.of(
                            BloodGroup.A_POSITIVE,
                            BloodGroup.AB_POSITIVE
                    ),

                    BloodGroup.B_NEGATIVE,
                    EnumSet.of(
                            BloodGroup.B_NEGATIVE,
                            BloodGroup.B_POSITIVE,
                            BloodGroup.AB_NEGATIVE,
                            BloodGroup.AB_POSITIVE
                    ),

                    BloodGroup.B_POSITIVE,
                    EnumSet.of(
                            BloodGroup.B_POSITIVE,
                            BloodGroup.AB_POSITIVE
                    ),

                    BloodGroup.AB_NEGATIVE,
                    EnumSet.of(
                            BloodGroup.AB_NEGATIVE,
                            BloodGroup.AB_POSITIVE
                    ),

                    BloodGroup.AB_POSITIVE,
                    EnumSet.of(BloodGroup.AB_POSITIVE)
            );

    private BloodCompatibilityUtil() {
    }

    public static boolean isCompatible(
            BloodGroup donor,
            BloodGroup recipient) {

        if (donor == null || recipient == null) {
            return false;
        }

        return COMPATIBILITY
                .getOrDefault(donor, Set.of())
                .contains(recipient);
    }
}
