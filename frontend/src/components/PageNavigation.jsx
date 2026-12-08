export default function PageNavigation({
  page,
  totalPages,
  hasNext,
  hasPrevious,
  onPageChange,
  label,
}) {
  if (totalPages <= 1) {
    return null;
  }

  return (
    <nav className="pagination-controls" aria-label={label}>
      <button
        className="button button-quiet"
        disabled={!hasPrevious}
        onClick={() => onPageChange(page - 1)}
        type="button"
      >
        Previous
      </button>
      <span aria-live="polite">Page {page + 1} of {totalPages}</span>
      <button
        className="button button-quiet"
        disabled={!hasNext}
        onClick={() => onPageChange(page + 1)}
        type="button"
      >
        Next
      </button>
    </nav>
  );
}
