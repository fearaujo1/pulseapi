import {
    useEffect,
    useId,
    useMemo,
    useRef,
    useState,
} from "react";

import {
    Check,
    ChevronDown,
    Search,
} from "lucide-react";

function FloatingSelect({
                            id: providedId,
                            name,
                            label,
                            value = "",
                            options = [],
                            onChange,
                            placeholder = "Selecione uma opção",
                            filter = false,
                            filterPlaceholder = "Pesquisar...",
                            loading = false,
                            loadingText = "Carregando...",
                            emptyMessage = "Nenhuma opção encontrada",
                            disabled = false,
                            required = false,
                            error,
                            helperText,
                            className = "",
                        }) {
    const generatedId = useId();

    const selectId =
        providedId ??
        name ??
        generatedId;

    const listboxId =
        `${selectId}-listbox`;

    const errorId = error
        ? `${selectId}-error`
        : undefined;

    const helperId =
        !error && helperText
            ? `${selectId}-helper`
            : undefined;

    const containerRef = useRef(null);
    const triggerRef = useRef(null);
    const searchRef = useRef(null);

    const [isOpen, setIsOpen] =
        useState(false);

    const [searchTerm, setSearchTerm] =
        useState("");

    const [activeIndex, setActiveIndex] =
        useState(-1);

    const selectedOption = useMemo(
        () =>
            options.find(
                (option) =>
                    String(option.value) ===
                    String(value)
            ),
        [options, value]
    );

    const filteredOptions = useMemo(() => {
        const normalizedSearch =
            normalizeText(searchTerm);

        if (!filter || !normalizedSearch) {
            return options;
        }

        return options.filter((option) => {
            const searchableContent = [
                option.label,
                option.searchText,
                option.value,
            ]
                .filter(Boolean)
                .join(" ");

            return normalizeText(
                searchableContent
            ).includes(normalizedSearch);
        });
    }, [
        filter,
        options,
        searchTerm,
    ]);

    const hasValue =
        Boolean(selectedOption);

    const labelFloating =
        isOpen ||
        hasValue;

    useEffect(() => {
        function handleOutsideClick(event) {
            if (
                containerRef.current &&
                !containerRef.current.contains(
                    event.target
                )
            ) {
                closeDropdown();
            }
        }

        document.addEventListener(
            "pointerdown",
            handleOutsideClick
        );

        return () => {
            document.removeEventListener(
                "pointerdown",
                handleOutsideClick
            );
        };
    }, []);

    useEffect(() => {
        if (!isOpen || !filter) {
            return;
        }

        const timeoutId = window.setTimeout(
            () => {
                searchRef.current?.focus();
            },
            0
        );

        return () =>
            window.clearTimeout(timeoutId);
    }, [filter, isOpen]);

    useEffect(() => {
        if (!isOpen) {
            return;
        }

        if (filteredOptions.length === 0) {
            setActiveIndex(-1);
            return;
        }

        setActiveIndex((currentIndex) => {
            if (
                currentIndex >= 0 &&
                currentIndex <
                filteredOptions.length
            ) {
                return currentIndex;
            }

            return 0;
        });
    }, [
        filteredOptions.length,
        isOpen,
    ]);

    useEffect(() => {
        if (
            !isOpen ||
            activeIndex < 0
        ) {
            return;
        }

        const activeOption =
            document.getElementById(
                `${listboxId}-option-${activeIndex}`
            );

        activeOption?.scrollIntoView({
            block: "nearest",
        });
    }, [
        activeIndex,
        isOpen,
        listboxId,
    ]);

    function openDropdown() {
        if (disabled || loading) {
            return;
        }

        setSearchTerm("");

        const selectedIndex =
            options.findIndex(
                (option) =>
                    String(option.value) ===
                    String(value)
            );

        setActiveIndex(
            selectedIndex >= 0
                ? selectedIndex
                : options.length > 0
                    ? 0
                    : -1
        );

        setIsOpen(true);
    }

    function closeDropdown({
                               restoreFocus = false,
                           } = {}) {
        setIsOpen(false);
        setSearchTerm("");
        setActiveIndex(-1);

        if (restoreFocus) {
            window.setTimeout(
                () =>
                    triggerRef.current?.focus(),
                0
            );
        }
    }

    function toggleDropdown() {
        if (isOpen) {
            closeDropdown();
            return;
        }

        openDropdown();
    }

    function selectOption(option) {
        if (option.disabled) {
            return;
        }

        onChange?.(
            option.value,
            option
        );

        closeDropdown({
            restoreFocus: true,
        });
    }

    function moveActiveIndex(direction) {
        if (filteredOptions.length === 0) {
            return;
        }

        setActiveIndex((currentIndex) => {
            let nextIndex =
                currentIndex;

            do {
                nextIndex =
                    (
                        nextIndex +
                        direction +
                        filteredOptions.length
                    ) %
                    filteredOptions.length;
            } while (
                filteredOptions[nextIndex]
                    ?.disabled &&
                nextIndex !== currentIndex
                );

            return nextIndex;
        });
    }

    function handleTriggerKeyDown(event) {
        if (
            event.key === "ArrowDown" ||
            event.key === "ArrowUp"
        ) {
            event.preventDefault();

            if (!isOpen) {
                openDropdown();
                return;
            }

            moveActiveIndex(
                event.key === "ArrowDown"
                    ? 1
                    : -1
            );

            return;
        }

        if (
            event.key === "Enter" ||
            event.key === " "
        ) {
            event.preventDefault();

            if (!isOpen) {
                openDropdown();
                return;
            }

            const option =
                filteredOptions[
                    activeIndex
                    ];

            if (option) {
                selectOption(option);
            }

            return;
        }

        if (event.key === "Escape") {
            event.preventDefault();

            closeDropdown({
                restoreFocus: true,
            });
        }
    }

    function handleSearchKeyDown(event) {
        if (event.key === "ArrowDown") {
            event.preventDefault();
            moveActiveIndex(1);
            return;
        }

        if (event.key === "ArrowUp") {
            event.preventDefault();
            moveActiveIndex(-1);
            return;
        }

        if (event.key === "Enter") {
            event.preventDefault();

            const option =
                filteredOptions[
                    activeIndex
                    ];

            if (option) {
                selectOption(option);
            }

            return;
        }

        if (event.key === "Escape") {
            event.preventDefault();

            closeDropdown({
                restoreFocus: true,
            });
        }
    }

    return (
        <div
            ref={containerRef}
            className={`relative w-full ${className}`}
        >
            <button
                ref={triggerRef}
                id={selectId}
                name={name}
                type="button"
                role="combobox"
                aria-haspopup="listbox"
                aria-expanded={isOpen}
                aria-controls={listboxId}
                aria-required={required}
                aria-invalid={Boolean(error)}
                aria-describedby={
                    errorId ?? helperId
                }
                disabled={disabled || loading}
                onClick={toggleDropdown}
                onKeyDown={
                    handleTriggerKeyDown
                }
                className={[
                    "relative flex h-11 w-full",
                    "items-center rounded-lg",
                    "border bg-white px-3",
                    "pr-10 text-left",
                    "text-[13px] text-slate-800",
                    "outline-none transition",
                    error
                        ? [
                            "border-red-400",
                            "focus:border-red-500",
                            "focus:ring-3",
                            "focus:ring-red-100",
                        ].join(" ")
                        : isOpen
                            ? [
                                "border-blue-500",
                                "ring-3",
                                "ring-blue-100",
                            ].join(" ")
                            : [
                                "border-slate-200",
                                "focus:border-blue-500",
                                "focus:ring-3",
                                "focus:ring-blue-100",
                            ].join(" "),
                    disabled || loading
                        ? [
                            "cursor-not-allowed",
                            "bg-slate-50",
                            "text-slate-500",
                            "opacity-70",
                        ].join(" ")
                        : "cursor-pointer",
                ].join(" ")}
            >
                <span
                    className={[
                        "min-w-0 flex-1 truncate",
                        !selectedOption &&
                        !isOpen
                            ? "text-transparent"
                            : "",
                        !selectedOption
                            ? "text-slate-400"
                            : "",
                    ].join(" ")}
                >
                    {loading
                        ? loadingText
                        : selectedOption
                            ? selectedOption.label
                            : isOpen
                                ? placeholder
                                : "\u00A0"}
                </span>

                <ChevronDown
                    size={16}
                    aria-hidden="true"
                    className={[
                        "absolute right-3",
                        "top-1/2",
                        "-translate-y-1/2",
                        "text-slate-400",
                        "transition-transform",
                        isOpen
                            ? "rotate-180 text-blue-600"
                            : "",
                    ].join(" ")}
                />
            </button>

            <label
                htmlFor={selectId}
                className={[
                    "pointer-events-none",
                    "absolute z-20",
                    "max-w-[calc(100%-3rem)]",
                    "truncate px-1",
                    "transition-all duration-150",
                    error
                        ? "text-red-500"
                        : isOpen
                            ? "text-blue-600"
                            : "text-slate-500",
                    disabled || loading
                        ? "bg-slate-50"
                        : "bg-white",
                    labelFloating
                        ? [
                            "-top-2",
                            "left-2.5",
                            "text-[10px]",
                            "font-semibold",
                        ].join(" ")
                        : [
                            "left-2.5",
                            "top-1/2",
                            "-translate-y-1/2",
                            "text-[12px]",
                            "font-medium",
                        ].join(" "),
                ].join(" ")}
            >
                {label}

                {required && (
                    <span className="ml-0.5 text-red-500">
                        *
                    </span>
                )}
            </label>

            {isOpen && (
                <div
                    className={[
                        "absolute left-0 right-0",
                        "top-[calc(100%+0.4rem)]",
                        "z-50 overflow-hidden",
                        "rounded-xl border",
                        "border-slate-200",
                        "bg-white",
                        "shadow-[0_16px_40px_rgba(15,23,42,0.14)]",
                    ].join(" ")}
                >
                    {filter && (
                        <div className="border-b border-slate-100 p-2">
                            <div className="flex h-9 items-center gap-2 rounded-lg border border-slate-200 bg-slate-50 px-3 focus-within:border-blue-500 focus-within:bg-white focus-within:ring-2 focus-within:ring-blue-100">
                                <Search
                                    size={15}
                                    aria-hidden="true"
                                    className="shrink-0 text-slate-400"
                                />

                                <input
                                    ref={searchRef}
                                    type="text"
                                    value={searchTerm}
                                    onChange={(
                                        event
                                    ) =>
                                        setSearchTerm(
                                            event.target
                                                .value
                                        )
                                    }
                                    onKeyDown={
                                        handleSearchKeyDown
                                    }
                                    placeholder={
                                        filterPlaceholder
                                    }
                                    aria-label={
                                        filterPlaceholder
                                    }
                                    className="min-w-0 flex-1 bg-transparent text-[12px] text-slate-800 outline-none placeholder:text-slate-400"
                                />
                            </div>
                        </div>
                    )}

                    <div
                        id={listboxId}
                        role="listbox"
                        aria-label={label}
                        className="max-h-60 overflow-y-auto p-1.5"
                    >
                        {filteredOptions.length >
                        0 ? (
                            filteredOptions.map(
                                (
                                    option,
                                    index
                                ) => {
                                    const selected =
                                        String(
                                            option.value
                                        ) ===
                                        String(value);

                                    const active =
                                        index ===
                                        activeIndex;

                                    return (
                                        <button
                                            key={
                                                option.value
                                            }
                                            id={`${listboxId}-option-${index}`}
                                            type="button"
                                            role="option"
                                            aria-selected={
                                                selected
                                            }
                                            disabled={
                                                option.disabled
                                            }
                                            tabIndex={-1}
                                            onMouseEnter={() =>
                                                setActiveIndex(
                                                    index
                                                )
                                            }
                                            onClick={() =>
                                                selectOption(
                                                    option
                                                )
                                            }
                                            className={[
                                                "flex w-full",
                                                "items-center",
                                                "gap-3 rounded-lg",
                                                "px-3 py-2.5",
                                                "text-left",
                                                "text-[12px]",
                                                "transition",
                                                selected
                                                    ? "bg-blue-50 font-semibold text-blue-700"
                                                    : active
                                                        ? "bg-slate-100 text-slate-900"
                                                        : "text-slate-700 hover:bg-slate-50",
                                                option.disabled
                                                    ? "cursor-not-allowed opacity-50"
                                                    : "",
                                            ].join(
                                                " "
                                            )}
                                        >
                                            <span className="min-w-0 flex-1 truncate">
                                                {
                                                    option.label
                                                }
                                            </span>

                                            {selected && (
                                                <Check
                                                    size={
                                                        15
                                                    }
                                                    aria-hidden="true"
                                                    className="shrink-0 text-blue-600"
                                                />
                                            )}
                                        </button>
                                    );
                                }
                            )
                        ) : (
                            <div className="px-3 py-6 text-center text-[12px] text-slate-500">
                                {emptyMessage}
                            </div>
                        )}
                    </div>
                </div>
            )}

            {error && (
                <p
                    id={errorId}
                    role="alert"
                    className="mt-1.5 text-[11px] font-medium text-red-600"
                >
                    {error}
                </p>
            )}

            {!error && helperText && (
                <p
                    id={helperId}
                    className="mt-1.5 text-[11px] text-slate-500"
                >
                    {helperText}
                </p>
            )}
        </div>
    );
}

function normalizeText(value) {
    return String(value ?? "")
        .normalize("NFD")
        .replace(
            /[\u0300-\u036f]/g,
            ""
        )
        .toLowerCase()
        .trim();
}

export default FloatingSelect;