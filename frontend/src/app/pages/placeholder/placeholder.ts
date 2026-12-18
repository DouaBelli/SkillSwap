import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

/** Shown for every address that does not exist. */
@Component({
  selector: 'app-placeholder',
  imports: [RouterLink],
  template: `
    <section class="page">
      <h1>{{ title }}</h1>
      <p class="muted">This address does not exist. <a routerLink="/offers">Back to offers</a></p>
    </section>
  `,
})
export class Placeholder {
  private readonly route = inject(ActivatedRoute);
  protected readonly title: string = this.route.snapshot.data['title'] ?? 'Page not found';
}
