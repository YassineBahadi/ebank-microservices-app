
import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';

import { CreditRequestService } from '../services/credit-request.service';
import { CreditRequest } from '../model/credit-request.model';

@Component({
  selector: 'app-credit-requests',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './credit-requests.html',
  styleUrl: './credit-requests.css'
})
export class CreditRequests implements OnInit {

  private fb = inject(FormBuilder);
  private creditService = inject(CreditRequestService);

  requests: CreditRequest[] = [];
  submittedRequest: CreditRequest | null = null;

  isLoading = false;
  isSubmitting = false;
  errorMessage = '';
  successMessage = '';

  creditForm = this.fb.nonNullable.group({
    amount: [10000, [Validators.required, Validators.min(1)]],
    duration: [12, [Validators.required, Validators.min(1)]]
  });

  ngOnInit(): void {
    this.loadMyRequests();
  }

  loadMyRequests(): void {
    this.isLoading = true;
    this.errorMessage = '';

    this.creditService.getMyRequests().subscribe({
      next: requests => {
        this.requests = requests;
        this.isLoading = false;
      },
      error: err => {
        this.errorMessage =
          err.error?.message || 'Impossible de charger vos demandes.';
        this.isLoading = false;
      }
    });
  }

  submitRequest(): void {
    if (this.creditForm.invalid || this.isSubmitting) {
      this.creditForm.markAllAsTouched();
      return;
    }

    this.isSubmitting = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.submittedRequest = null;

    this.creditService.createRequest(this.creditForm.getRawValue()).subscribe({
      next: request => {
        this.submittedRequest = request;
        this.successMessage = 'Votre demande a été envoyée avec succès.';
        this.isSubmitting = false;

        this.creditForm.reset({
          amount: 10000,
          duration: 12
        });

        this.loadMyRequests();
      },
      error: err => {
        this.errorMessage =
          err.error?.message || 'Une erreur est survenue lors de la demande.';
        this.isSubmitting = false;
      }
    });
  }
}
