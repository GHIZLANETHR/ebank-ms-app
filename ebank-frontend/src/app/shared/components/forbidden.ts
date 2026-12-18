import { Component } from '@angular/core';
import { MatCardModule } from '@angular/material/card';

@Component({
  selector: 'app-forbidden',
  imports: [MatCardModule],
  template: `
    <div style="padding: 30px">
      <mat-card style="padding: 20px">
        <h2>Accès refusé</h2>
        <p>Votre profil ne permet pas d'accéder à cette page.</p>
      </mat-card>
    </div>`
})
export class Forbidden {
}
