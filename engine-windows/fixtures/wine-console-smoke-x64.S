/* Win64 PE console fixture: write a fixed marker to stdout using Win32. */
.set image_base, 0x140000000
.text
.globl tung_console_start
tung_console_start:
    subq $56, %rsp                  /* Win64 shadow space, arguments and output count */
    movl $-11, %ecx                  /* STD_OUTPUT_HANDLE */
    call *get_stdout_iat(%rip)
    movq %rax, %rcx
    leaq marker(%rip), %rdx
    movl $marker_length, %r8d
    leaq 48(%rsp), %r9
    movq $0, 32(%rsp)
    movl $0, 48(%rsp)
    call *write_file_iat(%rip)
    movl $1, %ecx
    testl %eax, %eax
    jz done
    cmpl $marker_length, 48(%rsp)
    jne done
    xorl %ecx, %ecx
done:
    call *exit_process_iat(%rip)
    ud2

.section .rdata,"a"
marker:
    .ascii "tung-player-wine-win64-ok\n"
.set marker_length, . - marker

.section .idata$2,"a"
    .long kernel32_lookup - image_base, 0, 0, kernel32_name - image_base, get_stdout_iat - image_base

.section .idata$4,"a"
.balign 8
kernel32_lookup:
    .quad get_stdout_import - image_base, write_file_import - image_base, exit_process_import - image_base, 0

.section .idata$5,"aw"
.balign 8
get_stdout_iat:
    .quad get_stdout_import - image_base
write_file_iat:
    .quad write_file_import - image_base
exit_process_iat:
    .quad exit_process_import - image_base
    .quad 0

.section .idata$6,"a"
.balign 2
get_stdout_import:
    .short 0
    .string "GetStdHandle"
.balign 2
write_file_import:
    .short 0
    .string "WriteFile"
.balign 2
exit_process_import:
    .short 0
    .string "ExitProcess"

.section .idata$7,"a"
kernel32_name:
    .string "KERNEL32.dll"
