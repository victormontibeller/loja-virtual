export const LIMITE_SENHA_BYTES = 72;
export const MENSAGEM_SENHA_BYTES =
  'A senha deve ter no máximo 72 bytes em UTF-8; caracteres acentuados e emojis podem ocupar mais de um byte.';
export function senhaExcedeBytes(senha: string): boolean {
  return new TextEncoder().encode(senha).byteLength > LIMITE_SENHA_BYTES;
}
