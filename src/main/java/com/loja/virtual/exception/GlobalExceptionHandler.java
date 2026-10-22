package com.loja.virtual.exception;

import com.loja.virtual.validation.SenhaBcrypt;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.stream.Collectors;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
  public static ErrorResponse body(int status, String code, String message, String path) {
    return new ErrorResponse(
        Instant.now(), status, HttpStatus.valueOf(status).getReasonPhrase(), code, message, path);
  }

  private ResponseEntity<Object> error(int s, String c, String m, WebRequest r) {
    return ResponseEntity.status(s).body(body(s, c, m, r.getDescription(false)));
  }

  @ExceptionHandler(OperacaoException.class)
  public ResponseEntity<Object> domain(OperacaoException e, WebRequest r) {
    return error(e.getStatus(), e.getCodigo(), e.getMessage(), r);
  }

  @ExceptionHandler(jakarta.persistence.EntityNotFoundException.class)
  public ResponseEntity<Object> missing(Exception e, WebRequest r) {
    return error(404, "NAO_ENCONTRADO", "Recurso não encontrado.", r);
  }

  @ExceptionHandler({
    DataIntegrityViolationException.class,
    OptimisticLockingFailureException.class
  })
  public ResponseEntity<Object> conflict(Exception e, WebRequest r) {
    logger.warn("Conflito de persistência: " + e.getClass().getSimpleName());
    return error(409, "CONFLITO", "Registro duplicado ou operação em conflito.", r);
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<Object> auth(Exception e, WebRequest r) {
    return error(401, "NAO_AUTENTICADO", "Credenciais inválidas ou sessão expirada.", r);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<Object> forbidden(Exception e, WebRequest r) {
    return error(403, "ACESSO_NEGADO", "Acesso negado.", r);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<Object> invalid(Exception e, WebRequest r) {
    return error(400, "INVALIDO", "Operação inválida.", r);
  }

  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException e, HttpHeaders h, HttpStatusCode s, WebRequest r) {
    return error(400, "JSON_INVALIDO", "JSON mal formatado ou campo inválido.", r);
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException e, HttpHeaders h, HttpStatusCode s, WebRequest r) {
    if (e.getBindingResult().getFieldErrors().stream()
        .anyMatch(field -> "SenhaBcrypt".equals(field.getCode()))) {
      return error(400, "SENHA_INVALIDA", SenhaBcrypt.MENSAGEM, r);
    }
    String message =
        e.getBindingResult().getAllErrors().stream()
            .map(GlobalExceptionHandler::mensagemDeValidacao)
            .filter(text -> !text.isBlank())
            .distinct()
            .sorted()
            .limit(8)
            .collect(Collectors.joining(" "));
    return error(
        400,
        "VALIDACAO",
        message.isBlank() ? "Confira os campos obrigatórios e seus formatos." : message,
        r);
  }

  private static String mensagemDeValidacao(ObjectError error) {
    if (!error.contains(ConstraintViolation.class)) {
      return "";
    }
    var violation = error.unwrap(ConstraintViolation.class);
    if (!"com.loja.virtual.dto".equals(violation.getRootBeanClass().getPackageName())) {
      return "";
    }
    // Usa apenas o texto literal da anotação, nunca valores rejeitados ou mensagens interpoladas.
    String template = violation.getConstraintDescriptor().getMessageTemplate();
    return template.contains("{") || template.contains("}") ? "" : template;
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest r) {
    return error(
        status.value(),
        "REQUISICAO_INVALIDA",
        status.value() == 404
            ? "Recurso não encontrado."
            : "Confira a requisição e seus parâmetros.",
        r);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Object> unexpected(Exception e, WebRequest r) {
    logger.error("Falha interna: " + e.getClass().getSimpleName());
    return error(500, "INTERNO", "Erro interno. Tente novamente mais tarde.", r);
  }
}
