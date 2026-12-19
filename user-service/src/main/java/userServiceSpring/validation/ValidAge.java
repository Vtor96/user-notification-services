package userServiceSpring.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = AgeValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidAge {

    int min() default 14;
    int max() default 100;

    String message() default "Возраст должен быть от {min} до {max} лет";

    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
