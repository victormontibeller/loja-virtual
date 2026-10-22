package com.loja.virtual.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

public final class SenhaBcryptValidator implements ConstraintValidator<SenhaBcrypt, String> {
  public static boolean dentroDoLimite(String senha) {
    return senha == null
        || (senha.length() <= 72 && senha.getBytes(StandardCharsets.UTF_8).length <= 72);
  }

  @Override
  public boolean isValid(String senha, ConstraintValidatorContext context) {
    return dentroDoLimite(senha);
  }
}
