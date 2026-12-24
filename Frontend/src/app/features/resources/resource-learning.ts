import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Page, Feedback } from '../../shared/page';
import { Icon } from '../../shared/icon';
import { UserError } from '../../core/api';

interface Recommendation {
    resource: {
        id: string;
        title: string;
        level: string;
    };
    score: number;
    reasons: string[];
}

interface Competence {
    id: number;
    name: string;
    mastery: number;
}

interface LearningCourse {
    courseId: number;
    courseTitle: string;
    progress: number;
    priority: string;
    resources: Recommendation[];
}

interface LearningPlan {
    childId: number;
    requestedBy: string;
    role: string;
    averageProgress: number;
    averageMastery: number;
    weakCompetences: Competence[];
    courses: LearningCourse[];
    recommendation: string;
}

interface PedagogicalReport {
    childId: number;
    requestedBy: string;
    totalEvaluations: number;
    totalGameSessions: number | null;
    averageEvaluationScore: number | null;
    averageGameScore: number | null;
    globalScore: number | null;
    performanceLevel: string;
    strengths: string[];
    difficulties: string[];
    recommendedResources: Recommendation[];
    recommendation: string;
}

interface EvaluationRecommendation {
    id: string;
    childId: number;
    evaluationId: number;
    courseId: number;
    score: number;
    priority: string;
    resourceIds: string[];
    createdAt: string;
}

@Component({
    selector: 'ac-resource-learning',
    imports: [FormsModule, Feedback, Icon],
    templateUrl: './resource-learning.html',
})
export class ResourceLearning extends Page {

    mode = signal<'plan' | 'report' | 'evaluation'>('plan');

    childId: number | null = null;

    plan = signal<LearningPlan | null>(null);

    report = signal<PedagogicalReport | null>(null);

    evaluations =
        signal<EvaluationRecommendation[] | null>(null);

    changeMode(mode: 'plan' | 'report' | 'evaluation') {

        if (this.busy()) return;

        this.mode.set(mode);

        this.plan.set(null);
        this.report.set(null);
        this.evaluations.set(null);

        this.error.set('');
        this.notice.set('');
    }

    load() {

        if (!this.session.admin()) {
            this.error.set('Administrator access required.');
            return;
        }

        this.run(async () => {

            const childId = this.childId;
            const mode = this.mode();

            this.plan.set(null);
            this.report.set(null);
            this.evaluations.set(null);

            if (
                childId === null ||
                !Number.isSafeInteger(childId) ||
                childId <= 0
            ) {
                throw new UserError('Invalid child ID.');
            }

            // F3 : Learning Plan

            if (mode === 'plan') {

                const result =
                    await this.api.request<LearningPlan>(
                        'GET',
                        '/api/resources/learning-plan/' + childId
                    );

                this.plan.set(result);

            }

            // F4 : Pedagogical Report

            else if (mode === 'report') {

                const result =
                    await this.api.request<PedagogicalReport>(
                        'GET',
                        '/api/resources/pedagogical-report/' + childId
                    );

                this.report.set(result);

            }

            // F6 : Evaluation Recommendations

            else if (mode === 'evaluation') {

                const result =
                    await this.api.list<EvaluationRecommendation>(
                        '/api/resources/evaluation-recommendations/'
                        + childId,
                        item =>
                            typeof item.id === 'string' &&
                            Array.isArray(item.resourceIds)
                    );

                this.evaluations.set(result);

                console.log(
                    'Evaluations loaded:',
                    result.length
                );

            }

        });
    }
}
