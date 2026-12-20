import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Page, Feedback } from '../../shared/page';
import { Icon } from '../../shared/icon';
import { UserError } from '../../core/api';

interface Recommendation {
  resource: {
    id: string;
    title: string;
    description: string;
    type: string;
    level: string;
    ageMin: number;
    ageMax: number;
  };

  score: number;
  reasons: string[];
}

@Component({
  selector: 'ac-resource-recommendations',
  imports: [FormsModule, Feedback, Icon],
  templateUrl: './resource-recommendations.html',
})
export class ResourceRecommendations extends Page {

  mode = signal<'personal' | 'course'>('personal');

  recommendations = signal<Recommendation[]>([]);

  age: number | null = null;
  courseId: number | null = null;

  searched = signal(false);

  changeMode(mode: 'personal' | 'course') {
    this.mode.set(mode);
    this.recommendations.set([]);
    this.searched.set(false);
    this.error.set('');
    this.notice.set('');
  }

  load() {
    this.run(async () => {

      let path = '';

      this.recommendations.set([]);
      this.searched.set(true);

      if (this.mode() === 'personal') {

        if (
          this.age !== null &&
          (
            !Number.isInteger(this.age) ||
            this.age < 0 ||
            this.age > 120
          )
        ) {
          throw new UserError('Invalid age.');
        }

        path = '/api/resources/recommendations/me';

        if (this.age !== null) {
          path += '?age=' + this.age;
        }

      } else {

        if (
          this.courseId === null ||
          !Number.isSafeInteger(this.courseId) ||
          this.courseId <= 0
        ) {
          throw new UserError('Invalid course ID.');
        }

        path =
          '/api/resources/recommendations/course/'
          + this.courseId;
      }

      const result =
        await this.api.list<Recommendation>(
          path,
          r =>
            !!r.resource &&
            typeof r.resource.title === 'string' &&
            typeof r.score === 'number' &&
            Array.isArray(r.reasons)
        );

      this.recommendations.set(result);

    });
  }
}
