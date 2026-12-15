import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { finalize } from 'rxjs';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-recuperar-senha',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule],
  templateUrl: './recuperar-senha.html',
  styleUrl: './login.css',
})
export class RecuperarSenha {
  private readonly auth = inject(AuthService);
  private readonly destruidor = inject(DestroyRef);
  readonly retornarCompra = inject(ActivatedRoute).snapshot.queryParamMap.get('retorno') === 'finalizar-compra';
  readonly email = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.email, Validators.maxLength(160)],
  });
  readonly enviando = signal(false);
  readonly enviado = signal(false);
  readonly erro = signal('');

  solicitar(): void {
    if (this.enviando() || this.enviado()) return;
    this.email.setValue(this.email.value.trim());
    if (this.email.invalid) {
      this.email.markAsTouched();
      return;
    }
    this.enviando.set(true);
    this.erro.set('');
    this.auth.solicitarRedefinicao(this.email.value).pipe(
      takeUntilDestroyed(this.destruidor),
      finalize(() => this.enviando.set(false)),
    ).subscribe({
      next: () => this.enviado.set(true),
      error: () => this.erro.set('Não foi possível solicitar o link agora. Tente novamente.'),
    });
  }
}
