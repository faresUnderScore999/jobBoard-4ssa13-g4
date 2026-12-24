import { Component, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Page, Feedback } from '../../shared/page';
import { SignIn } from '../../shared/sign-in';
import { Icon } from '../../shared/icon';
import { id, UserError } from '../../core/api';
import { ResourceRecommendations } from './resource-recommendations';
import { ResourceLearning } from './resource-learning';
import { ResourceGameSummary } from './resource-game-summary';

interface ResourceFile {
  id: string;
  fileName: string;
  url: string;
  type: string;
  size: number;
}

interface Resource {
  id: string;
  title: string;
  description: string;
  type: string;
  level: string;
  ageMin: number;
  ageMax: number;
  categoryId: string | null;
  tagIds: string[];
  files: ResourceFile[];
}

type ResourceDraft = Omit<Resource, 'id'> & {
  id?: string;
};

const endpoint = '/api/resources';

interface ResourceStatistics {
  resourceId: string;
  totalConsultations: number;
  totalDuration: number;
  averageDuration: number;
  lastConsultation: string | null;
}
@Component({
  imports: [
    FormsModule,
    Feedback,
    Icon,
    SignIn,
    ResourceRecommendations,
    ResourceLearning,
    ResourceGameSummary,
  ], templateUrl: './resources.html',
})
export class Resources extends Page {

  tab = signal<
    'library' |
    'recommendations' |
    'learning' |
    'games'
  >('library');
  statistics = signal<ResourceStatistics | null>(null);

  loadStatistics(resource: Resource) {

    this.statistics.set(null);

    this.run(async () => {

      const result =
        await this.api.request<ResourceStatistics>(
          'GET',
          '/api/resources/statistics/' +
          id(resource.id)
        );

      this.statistics.set(result);

    });
  }

  resources = signal<Resource[]>([]);
  selected = signal<Resource | null>(null);
  editor = signal<ResourceDraft | null>(null);

  search = signal('');
  filter = signal('All');

  duration: number | null = null;

  types = ['IMAGE', 'VIDEO', 'DOCUMENT', 'EXERCISE'];

  levels = ['FACILE', 'MOYEN', 'DIFFICILE'];

  filtered = computed(() =>
    this.resources().filter(resource =>
      (this.filter() === 'All' ||
        resource.type === this.filter()) &&
      (
        resource.title + ' ' +
        (resource.description || '')
      ).toLowerCase().includes(
        this.search().trim().toLowerCase()
      )
    )
  );

  ngOnInit() {
    this.load();
  }

  private async refresh() {
    this.resources.set(
      await this.api.list<Resource>(
        endpoint,
        resource =>
          typeof resource.id === 'string' &&
          typeof resource.title === 'string'
      )
    );
  }

  load() {
    if (!this.session.subject()) return;

    this.run(async () => {
      await this.refresh();
    });
  }

  open(resource: Resource) {
    this.selected.set(resource);
    this.editor.set(null);
    this.statistics.set(null);
    this.duration = null;
  }

  back() {
    this.selected.set(null);
    this.editor.set(null);
    this.duration = null;
  }

  edit(resource?: Resource) {
    if (!this.session.staff()) return;

    this.selected.set(null);

    this.editor.set(
      resource
        ? { ...resource }
        : {
          title: '',
          description: '',
          type: 'DOCUMENT',
          level: 'FACILE',
          ageMin: 0,
          ageMax: 18,
          categoryId: null,
          tagIds: [],
          files: [],
        }
    );
  }

  save(draft: ResourceDraft) {
    if (!this.session.staff()) return;

    this.run(async () => {

      if (
        !draft.title.trim() ||
        !Number.isInteger(draft.ageMin) ||
        !Number.isInteger(draft.ageMax) ||
        draft.ageMin < 0 ||
        draft.ageMax > 120 ||
        draft.ageMin > draft.ageMax
      ) {
        throw new UserError(
          'Please check the title and age range.'
        );
      }

      const { id: resourceId, ...body } = draft;

      await this.api.request(
        resourceId ? 'PUT' : 'POST',
        endpoint +
        (resourceId ? '/' + id(resourceId) : ''),
        {
          ...body,
          title: draft.title.trim(),
        }
      );

      this.editor.set(null);
      this.search.set('');
      this.filter.set('All');

      await this.refresh();

      this.notice.set(
        'Resource saved successfully.'
      );

    }, true);
  }

  remove(resource: Resource) {
    if (!this.session.staff()) return;

    if (!confirm(
      'Delete this resource permanently?'
    )) return;

    this.run(async () => {

      await this.api.request(
        'DELETE',
        endpoint + '/' + id(resource.id)
      );

      this.selected.set(null);

      await this.refresh();

      this.notice.set(
        'Resource deleted successfully.'
      );

    }, true);
  }

  consult(resource: Resource) {

    if (!this.session.child()) return;

    const duration = this.duration;

    if (
      duration === null ||
      !Number.isInteger(duration) ||
      duration <= 0 ||
      duration > 2147483647
    ) return;

    this.run(async () => {

      await this.api.request(
        'POST',
        endpoint + '/consultations',
        {
          resourceId: resource.id,
          duration: duration,
        }
      );

      this.duration = null;

      this.notice.set(
        'Consultation recorded successfully.'
      );

    }, true);
  }
}
