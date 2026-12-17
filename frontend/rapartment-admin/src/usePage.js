import { ref } from 'vue';

export function usePage(loader) {
    const current = ref(1);
    const size = ref(10);
    const total = ref(0);
    const records = ref([]);
    const loading = ref(false);
    const error = ref('');

    async function load() {
        loading.value = true;
        error.value = '';
        try {
            const page = await loader({ current: current.value, size: size.value });
            records.value = page.records || [];
            total.value = page.total || 0;
        } catch (e) {
            error.value = e.message;
            records.value = [];
            total.value = 0;
        } finally {
            loading.value = false;
        }
    }

    function go(delta) {
        const next = current.value + delta;
        const max = Math.max(1, Math.ceil(total.value / size.value));
        if (next < 1 || next > max) {
            return;
        }
        current.value = next;
        load();
    }

    return { current, size, total, records, loading, error, load, go };
}
