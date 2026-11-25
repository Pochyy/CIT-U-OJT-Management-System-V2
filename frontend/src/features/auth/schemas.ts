import { z } from 'zod'

export const loginSchema = z.object({
  login: z.string().trim().min(1, 'Enter your student number or email.'),
  password: z.string().min(8, 'Password must be at least 8 characters.'),
})

export type LoginInput = z.infer<typeof loginSchema>

export const strongPassword = z
  .string()
  .min(10, 'Password must be at least 10 characters.')
  .max(72, 'Password must be at most 72 characters.')
  .regex(/[a-z]/, 'Password must include a lowercase letter.')
  .regex(/[A-Z]/, 'Password must include an uppercase letter.')
  .regex(/[0-9]/, 'Password must include a number.')
  .regex(/[^A-Za-z0-9]/, 'Password must include a special character.')

const optionalEmail = z
  .string()
  .trim()
  .max(255, 'Email must be at most 255 characters.')
  .refine(
    (value) => value === '' || z.string().email().safeParse(value).success,
    'Enter a valid email address.',
  )

export const registerStudentSchema = z
  .object({
    studentNumber: z.string().trim().min(1, 'Student number is required.').max(50),
    email: optionalEmail,
    firstName: z.string().trim().min(1, 'First name is required.').max(100),
    lastName: z.string().trim().min(1, 'Last name is required.').max(100),
    studentPassword: strongPassword,
    confirmPassword: z.string().min(1, 'Confirm your password.'),
    program: z.string().max(150).optional(),
    department: z.string().max(150).optional(),
    phone: z.string().max(50).optional(),
  })
  .refine((values) => values.studentPassword === values.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Passwords do not match.',
  })

export type RegisterStudentInput = z.infer<typeof registerStudentSchema>

export const registerCompanySchema = z
  .object({
    companyName: z.string().trim().min(1, 'Company name is required.').max(180),
    email: z.string().trim().email('Enter a valid company email.').max(255),
    firstName: z.string().trim().min(1, 'Contact first name is required.').max(100),
    lastName: z.string().trim().min(1, 'Contact last name is required.').max(100),
    companyPassword: strongPassword,
    confirmPassword: z.string().min(1, 'Confirm your password.'),
    phone: z.string().max(50).optional(),
    address: z.string().max(255).optional(),
  })
  .refine((values) => values.companyPassword === values.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Passwords do not match.',
  })

export type RegisterCompanyInput = z.infer<typeof registerCompanySchema>

export const registerCoordinatorSchema = z
  .object({
    inviteToken: z.string().trim().min(1, 'Invite token is required.'),
    firstName: z.string().trim().min(1, 'First name is required.').max(100),
    lastName: z.string().trim().min(1, 'Last name is required.').max(100),
    coordinatorPassword: strongPassword,
    confirmPassword: z.string().min(1, 'Confirm your password.'),
    department: z.string().max(150).optional(),
    program: z.string().max(150).optional(),
    employeeNumber: z.string().max(50).optional(),
  })
  .refine((values) => values.coordinatorPassword === values.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Passwords do not match.',
  })

export type RegisterCoordinatorInput = z.infer<typeof registerCoordinatorSchema>
