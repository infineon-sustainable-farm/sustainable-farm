package com.infineonbit.sustainablefarm.modules.accesstest;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.core.security.SharedRead;

/**
 * A controller of a fictional module "accesstest", for {@code ModuleRoleInterceptorTest}: the
 * default rule finds the module of a controller in its package.
 */
public class AccessTestController {

    public void list() {
    }

    @SharedRead
    public void pickList() {
    }

    public void create() {
    }

    @RequiresModuleRole(module = "accesstest", value = "APPROVER")
    public void approve() {
    }
}
