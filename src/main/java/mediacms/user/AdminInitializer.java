package mediacms.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Первый администратор берётся из ADMIN_USERNAME и ADMIN_PASSWORD: иначе выдать роль EDITOR некому. */
@Component
class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final AdminProperties admin;
    private final UserService users;

    AdminInitializer(AdminProperties admin, UserService users) {
        this.admin = admin;
        this.users = users;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!admin.isConfigured()) {
            log.info("ADMIN_USERNAME и ADMIN_PASSWORD не заданы, администратор не создаётся");
            return;
        }
        if (users.createAdminIfMissing(admin.username(), admin.password())) {
            log.info("Создан администратор {}", admin.username());
        }
    }
}
