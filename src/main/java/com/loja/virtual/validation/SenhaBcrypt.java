package com.loja.virtual.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Limite do BCrypt aplicado sem truncar, normalizar ou modificar a senha. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SenhaBcryptValidator.class)
public @interface SenhaBcrypt {
  String MENSAGEM =
      "A senha deve ter no máximo 72 bytes em UTF-8; caracteres acentuados e emojis podem ocupar mais de um byte.";

  String message() default MENSAGEM;

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
