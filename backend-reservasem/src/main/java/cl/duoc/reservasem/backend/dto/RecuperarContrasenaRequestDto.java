package cl.duoc.reservasem.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecuperarContrasenaRequestDto(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El formato de correo no es válido")
        String correo,

        @NotBlank(message = "La nueva contraseña es obligatoria")
        @Size(min = 5, message = "La contraseña debe tener al menos 5 caracteres")
        String nuevaContrasena
) {}
